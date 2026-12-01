#include <stdio.h>
#define CAPACITY 5

int items[CAPACITY];
int front = 0, count = 0;

int enqueue(int value) {
    if (count == CAPACITY)
        return 0;
    items[(front + count) % CAPACITY] = value;
    count++;
    return 1;
}

int dequeue(int *out) {
    if (count == 0)
        return 0;
    *out = items[front];
    front = (front + 1) % CAPACITY;
    count--;
    return 1;
}

int main(void) {
    int v;
    for (int i = 1; i <= 3; i++)
        enqueue(i * 100);
    while (dequeue(&v))
        printf("%d ", v);
    printf("\n");
    return 0;
}
