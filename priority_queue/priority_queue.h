#ifndef PRIORITY_QUEUE_H
#define PRIORITY_QUEUE_H

#include <stdbool.h>
#include <stddef.h>

typedef struct
{
    int value;
    int priority;
} PriorityQueueItem;

typedef struct
{
    PriorityQueueItem *items;
    size_t size;
    size_t capacity;
} PriorityQueue;

void priority_queue_init(PriorityQueue *queue);
void priority_queue_destroy(PriorityQueue *queue);
bool priority_queue_is_empty(const PriorityQueue *queue);
bool priority_queue_push(PriorityQueue *queue, int value, int priority);
bool priority_queue_peek(const PriorityQueue *queue, PriorityQueueItem *item);
bool priority_queue_pop(PriorityQueue *queue, PriorityQueueItem *item);

#endif
