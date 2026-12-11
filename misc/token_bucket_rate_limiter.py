"""Multi-tenant API rate limiter simulator.

Combines a Token Bucket (for smooth sustained throughput with controlled bursts)
and a Sliding Window Log (for strict per-window request caps) using a pluggable
clock so simulations run deterministically without sleeping.
"""

from __future__ import annotations

from collections import deque
from dataclasses import dataclass, field
from typing import Callable
 # AND NOW I'M MAKING SOME CHANGES

@dataclass(frozen=True)
class RateLimitDecision:
    allowed: bool
    tenant_id: str
    reason: str
    remaining_tokens: float
    retry_after_seconds: float = 0.0


@dataclass
class TenantBucket:
    capacity: float
    refill_rate_per_sec: float
    tokens: float
    last_refill: float
    window_seconds: float
    max_requests_per_window: int
    request_timestamps: deque[float] = field(default_factory=deque)


class HybridRateLimiter:
    """Enforces both token-bucket burst control and sliding-window caps."""

    def __init__(self, clock: Callable[[], float]) -> None:
        self._clock = clock
        self._tenants: dict[str, TenantBucket] = {}

    def register_tenant(
        self,
        tenant_id: str,
        *,
        capacity: float,
        refill_rate_per_sec: float,
        window_seconds: float,
        max_requests_per_window: int,
    ) -> None:
        if capacity <= 0 or refill_rate_per_sec <= 0:
            raise ValueError("capacity and refill_rate_per_sec must be positive")
        if window_seconds <= 0 or max_requests_per_window <= 0:
            raise ValueError("window_seconds and max_requests_per_window must be positive")

        now = self._clock()
        self._tenants[tenant_id] = TenantBucket(
            capacity=capacity,
            refill_rate_per_sec=refill_rate_per_sec,
            tokens=capacity,
            last_refill=now,
            window_seconds=window_seconds,
            max_requests_per_window=max_requests_per_window,
        )

    def allow(self, tenant_id: str, cost: float = 1.0) -> RateLimitDecision:
        if tenant_id not in self._tenants:
            raise KeyError(f"Unknown tenant: {tenant_id!r}")
        if cost <= 0:
            raise ValueError("cost must be positive")

        now = self._clock()
        bucket = self._tenants[tenant_id]

        # Refill token bucket based on elapsed time
        elapsed = max(0.0, now - bucket.last_refill)
        bucket.tokens = min(bucket.capacity, bucket.tokens + elapsed * bucket.refill_rate_per_sec)
        bucket.last_refill = now

        # Evict expired timestamps from sliding window
        cutoff = now - bucket.window_seconds
        while bucket.request_timestamps and bucket.request_timestamps[0] <= cutoff:
            bucket.request_timestamps.popleft()

        if len(bucket.request_timestamps) >= bucket.max_requests_per_window:
            oldest = bucket.request_timestamps[0]
            retry_after = max(0.0, (oldest + bucket.window_seconds) - now)
            return RateLimitDecision(
                allowed=False,
                tenant_id=tenant_id,
                reason="sliding_window_exceeded",
                remaining_tokens=round(bucket.tokens, 3),
                retry_after_seconds=round(retry_after, 3),
            )

        if bucket.tokens < cost:
            deficit = cost - bucket.tokens
            retry_after = deficit / bucket.refill_rate_per_sec
            return RateLimitDecision(
                allowed=False,
                tenant_id=tenant_id,
                reason="token_bucket_exhausted",
                remaining_tokens=round(bucket.tokens, 3),
                retry_after_seconds=round(retry_after, 3),
            )

        bucket.tokens -= cost
        bucket.request_timestamps.append(now)
        return RateLimitDecision(
            allowed=True,
            tenant_id=tenant_id,
            reason="ok",
            remaining_tokens=round(bucket.tokens, 3),
        )


class SimulatedClock:
    def __init__(self, start: float = 0.0) -> None:
        self.now = start

    def __call__(self) -> float:
        return self.now

    def advance(self, seconds: float) -> None:
        if seconds < 0:
            raise ValueError("Cannot move clock backwards")
        self.now += seconds


def run_simulation() -> None:
    clock = SimulatedClock()
    limiter = HybridRateLimiter(clock=clock)

    limiter.register_tenant(
        "free-tier",
        capacity=3.0,
        refill_rate_per_sec=0.5,
        window_seconds=10.0,
        max_requests_per_window=4,
    )
    limiter.register_tenant(
        "pro-tier",
        capacity=10.0,
        refill_rate_per_sec=5.0,
        window_seconds=10.0,
        max_requests_per_window=20,
    )

    events = [
        (0.0, "free-tier", 1.0),
        (0.0, "free-tier", 1.0),
        (0.0, "free-tier", 1.0),
        (0.0, "free-tier", 1.0),   # blocked by token bucket
        (2.5, "free-tier", 1.0),   # 1.25 tokens refilled -> allowed (4th in 10s window)
        (2.5, "free-tier", 1.0),   # blocked by sliding window (4/4 used)
        (0.0, "pro-tier", 4.0),    # heavy batch request -> allowed
        (0.0, "pro-tier", 7.0),    # blocked by token bucket (6.0 left)
    ]

    print("t(s) AAAA  | tenant     | cost | allowed | reason                  | tokens | retry_after")
    print("-" * 86)
    last_t = 0.0
    for offset, tenant, cost in events:
        if offset > 0:
            clock.advance(offset)
            last_t = clock()
        decision = limiter.allow(tenant, cost=cost)
        print(
            f"{last_t:5.1f} | {decision.tenant_id:<10} | {cost:4.1f} | "
            f"{str(decision.allowed):<7} | {decision.reason:<23} | "
            f"{decision.remaining_tokens:6.2f} | {decision.retry_after_seconds:5.2f}s"
        )


def _self_test() -> None:
    clock = SimulatedClock()
    limiter = HybridRateLimiter(clock=clock)
    limiter.register_tenant(
        "t1",
        capacity=2.0,
        refill_rate_per_sec=1.0,
        window_seconds=5.0,
        max_requests_per_window=3,
    )

    assert limiter.allow("t1").allowed is True
    assert limiter.allow("t1").allowed is True
    blocked = limiter.allow("t1")
    assert blocked.allowed is False
    assert blocked.reason == "token_bucket_exhausted"

    clock.advance(1.5)
    assert limiter.allow("t1").allowed is True

    clock.advance(1.5)
    window_blocked = limiter.allow("t1")
    assert window_blocked.allowed is False
    assert window_blocked.reason == "sliding_window_exceeded"

    clock.advance(2.1)
    assert limiter.allow("t1").allowed is True


if __name__ == "__main__":
    _self_test()
    run_simulation()
