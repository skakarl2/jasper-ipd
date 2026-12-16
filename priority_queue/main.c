#include "priority_queue.h"

#include <stdio.h>

int
main(void)
{
    PriorityQueue queue;
    PriorityQueueItem item;
    priority_queue_init(&queue);

    if (!priority_queue_push(&queue, 100, 2)
        || !priority_queue_push(&queue, 200, 5)
        || !priority_queue_push(&queue, 300, 1))
    {
        fputs("Unable to add an item to the priority queue.\n", stderr);
        priority_queue_destroy(&queue);
        return 1;
    }

    puts("Items in descending priority order:");
    while (priority_queue_pop(&queue, &item))
        printf("value=%d priority=%d\n", item.value, item.priority);

    priority_queue_destroy(&queue);
    return 0;
}
