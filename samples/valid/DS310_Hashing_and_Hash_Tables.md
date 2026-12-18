# Hash Tables and Hashing

A hash table is a data structure that stores key-value pairs and supports average constant time insertion, lookup and deletion. It combines an array with a hash function: the hash function converts a key into an integer index in the array.

## Hash Functions

A good hash function has three properties:

- **Deterministic**: the same key always produces the same hash value.
- **Uniform**: keys are spread evenly across the table to minimise collisions.
- **Fast**: it should run in constant time so that hashing does not dominate the operation.

A common example is polynomial rolling hashing for strings, which multiplies each character by a power of a base number and takes the result modulo the table size.

## Collision Resolution

A collision occurs when two different keys hash to the same index. There are two main families of solutions:

1. **Separate chaining** stores a linked list (or another small container) at every array slot; all keys that hash to the same slot are appended to that list.
2. **Open addressing** stores all entries directly in the array. When a slot is occupied, the algorithm probes the next slot. Linear probing checks the next slot one by one and suffers from primary clustering. Quadratic probing uses steps of 1, 4, 9, 16 and so on to reduce clustering. Double hashing uses a second hash function to compute the probe step and gives the most even distribution of the three.

Deleting an entry with open addressing requires a special deleted marker (tombstone) so that later lookups do not stop the probe sequence too early.

## Load Factor and Resizing

The load factor is the number of stored entries divided by the number of slots, written as alpha = n / m. As alpha approaches 1 with open addressing, the number of probes grows sharply. To keep operations fast, the table is resized when alpha exceeds a threshold such as 0.75: a larger array is allocated and every existing key is rehashed into it. Rehashing costs O(n) time but happens rarely, so the average cost per operation stays O(1).

## Complexity Analysis

The average time for insert, search and delete is O(1) when the hash function distributes keys well and the load factor is bounded. The worst case is O(n) when every key collides and all entries fall into one chain.

```java
int index = Math.floorMod(key.hashCode(), capacity);
```

## Applications

Hash tables are used in database hash indexes, in-memory caches, symbol tables of compilers, duplicate detection and set implementations. Java's HashMap and Python's dict are hash table implementations.

## Practice Questions

1. Explain why linear probing causes primary clustering.
2. What is the load factor and when should a hash table be resized?
3. Compare separate chaining and open addressing for deletion.
