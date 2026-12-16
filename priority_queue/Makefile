CC ?= cc
CFLAGS ?= -std=c11 -Wall -Wextra -Wpedantic -O2

.PHONY: all test clean

all: priority_queue_demo

priority_queue_demo: main.c priority_queue.c priority_queue.h
	$(CC) $(CFLAGS) -o $@ main.c priority_queue.c

priority_queue_test: test_priority_queue.c priority_queue.c priority_queue.h
	$(CC) $(CFLAGS) -o $@ test_priority_queue.c priority_queue.c

test: priority_queue_test
	./priority_queue_test

clean:
	rm -f priority_queue_demo priority_queue_test
