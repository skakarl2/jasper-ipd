#include "priority_queue.h"

#include <assert.h>
#include <stddef.h>

int
main(void)
{
    PriorityQueue queue;
    PriorityQueueItem item;
    priority_queue_init(&queue);

    assert(priority_queue_is_empty(&queue));
    assert(!priority_queue_peek(&queue, &item));
    assert(!priority_queue_pop(&queue, &item));
    assert(!priority_queue_push(NULL, 1, 1));

    assert(priority_queue_push(&queue, 10, 2));
    assert(priority_queue_push(&queue, 20, 7));
    assert(priority_queue_push(&queue, 30, -1));
    assert(priority_queue_push(&queue, 40, 7));

    assert(priority_queue_peek(&queue, &item));
    assert(item.priority == 7);
    assert(priority_queue_pop(&queue, &item));
    assert(item.priority == 7);

    int previous_priority = item.priority;
    size_t count = 1;
    while (priority_queue_pop(&queue, &item))
    {
        assert(item.priority <= previous_priority);
        previous_priority = item.priority;
        count++;
    }
    assert(count == 4);
    assert(priority_queue_is_empty(&queue));

    for (int i = 0; i < 100; i++)
        assert(priority_queue_push(&queue, i, i));
    for (int i = 99; i >= 0; i--)
    {
        assert(priority_queue_pop(&queue, &item));
        assert(item.value == i);
        assert(item.priority == i);
    }
    assert(!priority_queue_pop(&queue, &item));

    priority_queue_destroy(&queue);
    assert(priority_queue_is_empty(&queue));
    return 0;
}
