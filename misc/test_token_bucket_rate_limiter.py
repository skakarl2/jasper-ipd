import unittest

from token_bucket_rate_limiter import HybridRateLimiter, SimulatedClock


class HybridRateLimiterTests(unittest.TestCase):
    def setUp(self) -> None:
        self.clock = SimulatedClock()
        self.limiter = HybridRateLimiter(clock=self.clock)

    def test_token_bucket_exhaustion_reports_retry_after(self) -> None:
        self.limiter.register_tenant(
            "t", capacity=2.0, refill_rate_per_sec=2.0,
            window_seconds=100.0, max_requests_per_window=100,
        )
        self.assertTrue(self.limiter.allow("t").allowed)
        self.assertTrue(self.limiter.allow("t").allowed)

        self.clock.advance(0.25)  # refills 0.5 tokens
        blocked = self.limiter.allow("t")

        self.assertFalse(blocked.allowed)
        self.assertEqual(blocked.reason, "token_bucket_exhausted")
        self.assertAlmostEqual(blocked.retry_after_seconds, 0.25)

    def test_refill_is_capped_at_capacity(self) -> None:
        self.limiter.register_tenant(
            "t", capacity=3.0, refill_rate_per_sec=1.0,
            window_seconds=1000.0, max_requests_per_window=1000,
        )
        self.clock.advance(500.0)  # would refill 500 tokens without the cap

        allowed = [self.limiter.allow("t").allowed for _ in range(4)]

        self.assertEqual(allowed, [True, True, True, False])

    def test_sliding_window_blocks_and_recovers(self) -> None:
        self.limiter.register_tenant(
            "t", capacity=10.0, refill_rate_per_sec=100.0,
            window_seconds=10.0, max_requests_per_window=2,
        )
        self.assertTrue(self.limiter.allow("t").allowed)  # t=0
        self.clock.advance(1.0)
        self.assertTrue(self.limiter.allow("t").allowed)  # t=1

        self.clock.advance(1.0)  # t=2
        blocked = self.limiter.allow("t")
        self.assertFalse(blocked.allowed)
        self.assertEqual(blocked.reason, "sliding_window_exceeded")
        self.assertAlmostEqual(blocked.retry_after_seconds, 8.0)

        self.clock.advance(8.0)  # t=10: the t=0 request leaves the window
        self.assertTrue(self.limiter.allow("t").allowed)

    def test_cost_above_remaining_tokens_is_rejected(self) -> None:
        self.limiter.register_tenant(
            "t", capacity=10.0, refill_rate_per_sec=5.0,
            window_seconds=10.0, max_requests_per_window=20,
        )
        self.assertTrue(self.limiter.allow("t", cost=4.0).allowed)

        blocked = self.limiter.allow("t", cost=7.0)

        self.assertFalse(blocked.allowed)
        self.assertEqual(blocked.reason, "token_bucket_exhausted")
        self.assertEqual(blocked.remaining_tokens, 6.0)

    def test_tenants_are_isolated(self) -> None:
        for tenant in ("a", "b"):
            self.limiter.register_tenant(
                tenant, capacity=1.0, refill_rate_per_sec=0.1,
                window_seconds=10.0, max_requests_per_window=10,
            )
        self.assertTrue(self.limiter.allow("a").allowed)
        self.assertFalse(self.limiter.allow("a").allowed)

        self.assertTrue(self.limiter.allow("b").allowed)

    def test_unknown_tenant_raises_key_error(self) -> None:
        with self.assertRaises(KeyError):
            self.limiter.allow("missing")

    def test_non_positive_cost_raises_value_error(self) -> None:
        self.limiter.register_tenant(
            "t", capacity=1.0, refill_rate_per_sec=1.0,
            window_seconds=10.0, max_requests_per_window=10,
        )
        with self.assertRaises(ValueError):
            self.limiter.allow("t", cost=0.0)

    def test_invalid_registration_raises_value_error(self) -> None:
        with self.assertRaises(ValueError):
            self.limiter.register_tenant(
                "t", capacity=0.0, refill_rate_per_sec=1.0,
                window_seconds=10.0, max_requests_per_window=10,
            )
        with self.assertRaises(ValueError):
            self.limiter.register_tenant(
                "t", capacity=1.0, refill_rate_per_sec=1.0,
                window_seconds=10.0, max_requests_per_window=0,
            )

    def test_clock_cannot_move_backwards(self) -> None:
        with self.assertRaises(ValueError):
            self.clock.advance(-1.0)


if __name__ == "__main__":
    unittest.main()
