package cis.strath;

import java.util.*;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class OurConcurrentHashMap<K, V> implements Map<K, V> {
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

    @Override
    public V put(K key, V value) {
        int bucketIndex = hash(key);
        int stripe = getStripe(bucketIndex);
        locks[stripe].lock();
        try {
            Node<K, V> head = buckets[bucketIndex];
            Node<K, V> curr = head;
            while (curr != null) {
                if (curr.key.equals(key)) {
                    V oldValue = curr.value;
                    curr.value = value;
                    return oldValue;
                }
                curr = curr.next;
            }
            Node<K, V> newNode = new Node<>(key, value);
            newNode.next = head;
            buckets[bucketIndex] = newNode;
            return null;
        } finally {
            locks[stripe].unlock();
        }
    }

    @Override
    public V get(Object key) {
        int bucketIndex = hash((K)key);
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

    @Override
    public V remove(Object key) {
        int bucketIndex = hash((K)key);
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
                    return curr.value;
                }
                prev = curr;
                curr = curr.next;
            }
            return null;
        } finally {
            locks[stripe].unlock();
        }
    }

    @Override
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

    @Override
    public boolean isEmpty() {
        return size() == 0;
    }

    @Override
    public boolean containsKey(Object key) {
        return get(key) != null;
    }

    @Override
    public boolean containsValue(Object value) {
        for (Lock lock : locks) {
            lock.lock();
        }

        try {
            for (int i = 0; i < capacity; i++) {
                Node<K, V> curr = buckets[i];
                while (curr != null) {
                    if (curr.value.equals(value)) {
                        return true;
                    }
                    curr = curr.next;
                }
            }
            return false;
        } finally {
            for (int i = locks.length - 1; i >= 0; i--) {
                locks[i].unlock();
            }
        }
    }

    @Override
    public void putAll(Map<? extends K, ? extends V> m) {
        for (Entry<? extends K, ? extends V> entry : m.entrySet()) {
            put(entry.getKey(), entry.getValue());
        }
    }

    @Override
    public void clear() {
        for (Lock lock : locks) {
            lock.lock();
        }

        try {
            Arrays.fill(buckets, null);
        } finally {
            for (int i = locks.length - 1; i >= 0; i--) {
                locks[i].unlock();
            }
        }
    }

    @Override
    public Set<K> keySet() {
        Set<K> keys = new HashSet<>();
        for (Lock lock : locks) {
            lock.lock();
        }

        try {
            for (int i = 0; i < capacity; i++) {
                Node<K, V> curr = buckets[i];
                while (curr != null) {
                    keys.add(curr.key);
                    curr = curr.next;
                }
            }
            return keys;
        } finally {
            for (int i = locks.length - 1; i >= 0; i--) {
                locks[i].unlock();
            }
        }
    }

    @Override
    public Collection<V> values() {
        List<V> values = new ArrayList<>();
        for (Lock lock : locks) {
            lock.lock();
        }

        try {
            for (int i = 0; i < capacity; i++) {
                Node<K, V> curr = buckets[i];
                while (curr != null) {
                    values.add(curr.value);
                    curr = curr.next;
                }
            }
            return values;
        } finally {
            for (int i = locks.length - 1; i >= 0; i--) {
                locks[i].unlock();
            }
        }
    }

    @Override
    public Set<Entry<K, V>> entrySet() {
        Set<Entry<K, V>> entries = new HashSet<>();
        for (Lock lock : locks) {
            lock.lock();
        }

        try {
            for (int i = 0; i < capacity; i++) {
                Node<K, V> curr = buckets[i];
                while (curr != null) {
                    entries.add(new AbstractMap.SimpleEntry<>(curr.key, curr.value));
                    curr = curr.next;
                }
            }
            return entries;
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