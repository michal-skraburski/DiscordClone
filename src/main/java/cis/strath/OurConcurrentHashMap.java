package cis.strath;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class OurConcurrentHashMap<K, V> {
    private static final int DEFAULT_STRIPES = 16;
    private static final int DEFAULT_CAPACITY = 64;
    private final Lock[] locks;
    private final Node<K, V>[] buckets;
    private final int capacity;

    public OurConcurrentHashMap(int stripes, int capacity) {
        this.locks = new ReentrantLock[stripes];
        for (int i = 0; i < stripes; i++) {
            locks[i] = new ReentrantLock();
        }
        this.capacity = capacity;
        this.buckets = (Node<K, V>[]) new Node[capacity];
    }

    public OurConcurrentHashMap() {
        this(DEFAULT_STRIPES, DEFAULT_CAPACITY);
    }

    private int hash(K key) {
        return Math.abs(key.hashCode() % capacity);
    }

    private int getStripe(int bucketIndex) {
        return bucketIndex % locks.length;
    }

    public void put(K key, V value) {
        int bucketIndex = hash(key);
        int stripe = getStripe(bucketIndex);
        locks[stripe].lock();
        try {
            Node<K, V> head = buckets[bucketIndex];
            Node<K, V> curr = head;
            while (curr != null) {
                if (curr.key.equals(key)) {
                    curr.value = value;
                    return;
                }
                curr = curr.next;
            }
            Node<K, V> newNode = new Node<>(key, value);
            newNode.next = head;
            buckets[bucketIndex] = newNode;
        } finally {
            locks[stripe].unlock();
        }
    }

    public V get(K key) {
        int bucketIndex = hash(key);
        int stripe = getStripe(bucketIndex);
        locks[stripe].lock();
        try {
            Node<K, V> curr = buckets[bucketIndex];
            while (curr != null) {
                if (curr.key.equals(key)) {
                    return curr.value;
                }
                curr = curr.next;
            }
            return null;
        } finally {
            locks[stripe].unlock();
        }
    }

    public void remove(K key) {
        int bucketIndex = hash(key);
        int stripe = getStripe(bucketIndex);
        locks[stripe].lock();
        try {
            Node<K, V> prev = null;
            Node<K, V> curr = buckets[bucketIndex];
            while (curr != null) {
                if (curr.key.equals(key)) {
                    if (prev == null) {
                        buckets[bucketIndex] = curr.next;
                    } else {
                        prev.next = curr.next;
                    }
                    return;
                }
                prev = curr;
                curr = curr.next;
            }
        } finally {
            locks[stripe].unlock();
        }
    }

    public int size() {
        for (Lock lock : locks) {
            lock.lock();
        }

        try {
            int count = 0;
            for (int i = 0; i < capacity; i++) {
                Node<K, V> curr = buckets[i];
                while (curr != null) {
                    count++;
                    curr = curr.next;
                }
            }
            return count;
        } finally {
            for (int i = locks.length - 1; i >= 0; i--) {
                locks[i].unlock();
            }
        }
    }

    public List<V> values() {
        for (Lock lock : locks) {
            lock.lock();
        }

        try {
            List<V> valuesList = new ArrayList<>();
            for (int i = 0; i < capacity; i++) {
                Node<K, V> curr = buckets[i];
                while (curr != null) {
                    valuesList.add(curr.value);
                    curr = curr.next;
                }
            }
            return valuesList;
        } finally {
            for (int i = locks.length - 1; i >= 0; i--) {
                locks[i].unlock();
            }
        }
    }

    private static class Node<K, V> {
        final K key;
        V value;
        Node<K, V> next;

        Node(K key, V value) {
            this.key = key;
            this.value = value;
        }
    }
}