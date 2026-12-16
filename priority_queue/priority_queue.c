#include "priority_queue.h"

#include <stdint.h>
#include <stdlib.h>

static void
swap_items(PriorityQueueItem *left, PriorityQueueItem *right)
{
    PriorityQueueItem temporary = *left;
    *left = *right;
    *right = temporary;
}

static bool
higher_priority(const PriorityQueueItem *left, const PriorityQueueItem *right)
{
    return left->priority > right->priority;
}
// here's a human addition comment
static bool
reserve_one(PriorityQueue *queue)
{
    if (queue->size < queue->capacity)
        return true;

    size_t new_capacity = queue->capacity == 0 ? 8 : queue->capacity;
    if (queue->capacity != 0)
    {
        if (queue->capacity > SIZE_MAX / 2)
            return false;
        new_capacity = queue->capacity * 2;
    }

    if (new_capacity > SIZE_MAX / sizeof(*queue->items))
        return false;

    PriorityQueueItem *items =
        realloc(queue->items, new_capacity * sizeof(*queue->items));
    if (items == NULL)
        return false;

    queue->items = items;
    queue->capacity = new_capacity;
    return true;
}

void
priority_queue_init(PriorityQueue *queue)
{
    if (queue == NULL)
        return;

    queue->items = NULL;
    queue->size = 0;
    queue->capacity = 0;
}

void
priority_queue_destroy(PriorityQueue *queue)
{
    if (queue == NULL)
        return;

    free(queue->items);
    priority_queue_init(queue);
}

bool
priority_queue_is_empty(const PriorityQueue *queue)
{
    return queue == NULL || queue->size == 0;
}

bool
priority_queue_push(PriorityQueue *queue, int value, int priority)
{
    if (queue == NULL || !reserve_one(queue))
        return false;

    size_t index = queue->size++;
    queue->items[index] = (PriorityQueueItem){.value = value,
                                              .priority = priority};

    while (index > 0)
    {
        size_t parent = (index - 1) / 2;
        if (!higher_priority(&queue->items[index], &queue->items[parent]))
            break;
        swap_items(&queue->items[index], &queue->items[parent]);
        index = parent;
    }

    return true;
}

bool
priority_queue_peek(const PriorityQueue *queue, PriorityQueueItem *item)
{
    if (queue == NULL || item == NULL || queue->size == 0)
        return false;

    *item = queue->items[0];
    return true;
}

bool
priority_queue_pop(PriorityQueue *queue, PriorityQueueItem *item)
{
    if (queue == NULL || item == NULL || queue->size == 0)
        return false;

    *item = queue->items[0];
    queue->size--;
    if (queue->size == 0)
        return true;

    queue->items[0] = queue->items[queue->size];

    size_t index = 0;
    while (index < queue->size / 2)
    {
        size_t left = index * 2 + 1;
        size_t right = left + 1;
        size_t child = left;

        if (right < queue->size
            && higher_priority(&queue->items[right], &queue->items[left]))
            child = right;

        if (!higher_priority(&queue->items[child], &queue->items[index]))
            break;

        swap_items(&queue->items[index], &queue->items[child]);
        index = child;
    }

    return true;
}
