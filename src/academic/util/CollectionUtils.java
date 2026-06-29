package academic.util;

import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class CollectionUtils {

    public static <T> List<T> filter(List<T> list, Predicate<T> predicate) {
        return list.stream()
                   .filter(predicate)
                   .collect(Collectors.toList());
    }

    public static <T, R> List<R> map(List<T> list, Function<T, R> mapper) {
        return list.stream()
                   .map(mapper)
                   .collect(Collectors.toList());
    }

    public static <T> Optional<T> findFirst(List<T> list, Predicate<T> predicate) {
        return list.stream()
                   .filter(predicate)
                   .findFirst();
    }


    public static <T, K> Map<K, List<T>> groupBy(List<T> list, Function<T, K> keyExtractor) {
        return list.stream()
                   .collect(Collectors.groupingBy(keyExtractor));
    }


    public static <T> boolean anyMatch(List<T> list, Predicate<T> predicate) {
        return list.stream().anyMatch(predicate);
    }

    public static <T> boolean allMatch(List<T> list, Predicate<T> predicate) {
        return list.stream().allMatch(predicate);
    }


    public static <T> void sort(List<T> list, Comparator<T> comparator) {
        list.sort(comparator);
    }

 
    public static <T> List<T> distinct(List<T> list) {
        return list.stream()
                   .distinct()
                   .collect(Collectors.toList());
    }

    public static <T> Pair<List<T>, List<T>> partition(List<T> list, Predicate<T> predicate) {
        Map<Boolean, List<T>> partitioned = list.stream()
                                                 .collect(Collectors.partitioningBy(predicate));
        return new Pair<>(partitioned.get(true), partitioned.get(false));
    }


    public static class Pair<F, S> {
        private final F first;
        private final S second;

        public Pair(F first, S second) {
            this.first = first;
            this.second = second;
        }

        public F getFirst() {
            return first;
        }

        public S getSecond() {
            return second;
        }

        @Override
        public String toString() {
            return "Pair{" + "first=" + first + ", second=" + second + '}';
        }
    }


    public static <T extends Number> double sum(List<T> list) {
        return list.stream()
                   .mapToDouble(Number::doubleValue)
                   .sum();
    }

 
    public static <T extends Number> OptionalDouble average(List<T> list) {
        return list.stream()
                   .mapToDouble(Number::doubleValue)
                   .average();
    }


    public static <T> Optional<T> max(List<T> list, Comparator<T> comparator) {
        return list.stream()
                   .max(comparator);
    }

    public static <T> Optional<T> min(List<T> list, Comparator<T> comparator) {
        return list.stream()
                   .min(comparator);
    }
}
