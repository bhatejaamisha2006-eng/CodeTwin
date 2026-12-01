#include <stdio.h>
#include <stdlib.h>
#define SIZE 10

/* stack implementation using array */
int arr[SIZE];
int pos = -1;   /* index of top element */

void insert(int x)
{
    if (pos == SIZE - 1)
    {
        printf("Overflow!\n");
        return;
    }
    arr[++pos] = x;
}

int removeTop(void)
{
    if (pos == -1)
    {
        printf("Underflow!\n");
        return -1;
    }
    return arr[pos--];
}

int main(void)
{
    insert(5);
    insert(15);
    insert(25);
    printf("%d\n", removeTop());
    printf("%d\n", removeTop());
    return 0;
}
