package cis.strath;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class OurConcurrentHashMap<K, V> {
    private final int NUM_BUCKETS = 16;
    private final List<Lock> locks = new ArrayList<>(NUM_BUCKETS);
    private final List<Bucket<K, V>> buckets = new ArrayList<>(NUM_BUCKETS);

    public OurConcurrentHashMap() {
        for (int i = 0; i < NUM_BUCKETS; i++) {
            locks.add(new ReentrantLock());
            buckets.add(new Bucket<>());
        }
    }

    private int getBucketIndex(K key) {
        return Math.abs(key.hashCode() % NUM_BUCKETS);
    }

    public V get(K key) {
        int idx = getBucketIndex(key);
        Lock lock = locks.get(idx);
        lock.lock();
        try {
            return buckets.get(idx).get(key);
        } finally {
            lock.unlock();
        }
    }

    public void put(K key, V value) {
        int idx = getBucketIndex(key);
        Lock lock = locks.get(idx);
        lock.lock();
        try {
            buckets.get(idx).put(key, value);
        } finally {
            lock.unlock();
        }
    }

    public void remove(K key) {
        int idx = getBucketIndex(key);
        Lock lock = locks.get(idx);
        lock.lock();
        try {
            buckets.get(idx).remove(key);
        } finally {
            lock.unlock();
        }
    }

    static class Bucket<K, V> {
        private static class Node<K, V> {
            final K key;
            V value;
            Node<K, V> next;

            Node(K key, V value) {
                this.key = key;
                this.value = value;
                this.next = null;
            }
        }

        private Node<K, V> head;

        public V get(K key) {
            Node<K, V> current = head;
            while (current != null) {
                if (current.key.equals(key)) {
                    return current.value;
                }
                current = current.next;
            }
            return null;
        }

        public void put(K key, V value) {
            Node<K, V> current = head;
            while (current != null) {
                if (current.key.equals(key)) {
                    current.value = value;
                    return;
                }
                current = current.next;
            }
            Node<K, V> newNode = new Node<>(key, value);
            newNode.next = head;
            head = newNode;
        }

        public void remove(K key) {
            Node<K, V> current = head;
            Node<K, V> prev = null;
            while (current != null) {
                if (current.key.equals(key)) {
                    if (prev == null) {
                        head = current.next;
                    } else {
                        prev.next = current.next;
                    }
                    return;
                }
                prev = current;
                current = current.next;
            }
        }
    }
}
