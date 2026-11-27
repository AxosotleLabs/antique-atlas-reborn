package net.axolabs.antique_atlas_reborn.network.legacy;

import java.util.function.Function;

/**
 * Минимальный бэкпорт StreamCodec (1.20.5+) для 1.20.1: тот же API, что использует мод, чтобы пакеты писались одинаково.
 * На 1.20.1 импорт net.minecraft.network.codec заменяется сюда (stonecutter.gradle.kts).
 */
public interface StreamCodec<B, V> extends StreamDecoder<B, V>, StreamEncoder<B, V> {

    static <B, V> StreamCodec<B, V> of(StreamEncoder<B, V> encoder, StreamDecoder<B, V> decoder) {
        return new StreamCodec<>() {
            @Override
            public V decode(B buf) {
                return decoder.decode(buf);
            }

            @Override
            public void encode(B buf, V value) {
                encoder.encode(buf, value);
            }
        };
    }

    static <B, V> StreamCodec<B, V> unit(V value) {
        return of((buf, v) -> {
        }, buf -> value);
    }

    default <O> StreamCodec<B, O> apply(CodecOperation<B, V, O> operation) {
        return operation.apply(this);
    }

    default <O> StreamCodec<B, O> map(Function<? super V, ? extends O> to, Function<? super O, ? extends V> from) {
        return of((buf, o) -> encode(buf, from.apply(o)), buf -> to.apply(decode(buf)));
    }

    @SuppressWarnings("unchecked")
    default <S extends B> StreamCodec<S, V> cast() {
        return (StreamCodec<S, V>) this;
    }

    static <B, C, T1> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1, Function<T1, C> ctor) {
        return of((buf, v) -> c1.encode(buf, g1.apply(v)), buf -> ctor.apply(c1.decode(buf)));
    }

    static <B, C, T1, T2> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1,
                                                       StreamCodec<? super B, T2> c2, Function<C, T2> g2,
                                                       Function2<T1, T2, C> ctor) {
        return of((buf, v) -> {
            c1.encode(buf, g1.apply(v));
            c2.encode(buf, g2.apply(v));
        }, buf -> ctor.apply(c1.decode(buf), c2.decode(buf)));
    }

    static <B, C, T1, T2, T3> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1,
                                                           StreamCodec<? super B, T2> c2, Function<C, T2> g2,
                                                           StreamCodec<? super B, T3> c3, Function<C, T3> g3,
                                                           Function3<T1, T2, T3, C> ctor) {
        return of((buf, v) -> {
            c1.encode(buf, g1.apply(v));
            c2.encode(buf, g2.apply(v));
            c3.encode(buf, g3.apply(v));
        }, buf -> {
            var t1 = c1.decode(buf);
            var t2 = c2.decode(buf);
            return ctor.apply(t1, t2, c3.decode(buf));
        });
    }

    static <B, C, T1, T2, T3, T4> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1,
                                                               StreamCodec<? super B, T2> c2, Function<C, T2> g2,
                                                               StreamCodec<? super B, T3> c3, Function<C, T3> g3,
                                                               StreamCodec<? super B, T4> c4, Function<C, T4> g4,
                                                               Function4<T1, T2, T3, T4, C> ctor) {
        return of((buf, v) -> {
            c1.encode(buf, g1.apply(v));
            c2.encode(buf, g2.apply(v));
            c3.encode(buf, g3.apply(v));
            c4.encode(buf, g4.apply(v));
        }, buf -> {
            var t1 = c1.decode(buf);
            var t2 = c2.decode(buf);
            var t3 = c3.decode(buf);
            return ctor.apply(t1, t2, t3, c4.decode(buf));
        });
    }

    static <B, C, T1, T2, T3, T4, T5> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1,
                                                                   StreamCodec<? super B, T2> c2, Function<C, T2> g2,
                                                                   StreamCodec<? super B, T3> c3, Function<C, T3> g3,
                                                                   StreamCodec<? super B, T4> c4, Function<C, T4> g4,
                                                                   StreamCodec<? super B, T5> c5, Function<C, T5> g5,
                                                                   Function5<T1, T2, T3, T4, T5, C> ctor) {
        return of((buf, v) -> {
            c1.encode(buf, g1.apply(v));
            c2.encode(buf, g2.apply(v));
            c3.encode(buf, g3.apply(v));
            c4.encode(buf, g4.apply(v));
            c5.encode(buf, g5.apply(v));
        }, buf -> {
            var t1 = c1.decode(buf);
            var t2 = c2.decode(buf);
            var t3 = c3.decode(buf);
            var t4 = c4.decode(buf);
            return ctor.apply(t1, t2, t3, t4, c5.decode(buf));
        });
    }

    static <B, C, T1, T2, T3, T4, T5, T6> StreamCodec<B, C> composite(StreamCodec<? super B, T1> c1, Function<C, T1> g1,
                                                                       StreamCodec<? super B, T2> c2, Function<C, T2> g2,
                                                                       StreamCodec<? super B, T3> c3, Function<C, T3> g3,
                                                                       StreamCodec<? super B, T4> c4, Function<C, T4> g4,
                                                                       StreamCodec<? super B, T5> c5, Function<C, T5> g5,
                                                                       StreamCodec<? super B, T6> c6, Function<C, T6> g6,
                                                                       Function6<T1, T2, T3, T4, T5, T6, C> ctor) {
        return of((buf, v) -> {
            c1.encode(buf, g1.apply(v));
            c2.encode(buf, g2.apply(v));
            c3.encode(buf, g3.apply(v));
            c4.encode(buf, g4.apply(v));
            c5.encode(buf, g5.apply(v));
            c6.encode(buf, g6.apply(v));
        }, buf -> {
            var t1 = c1.decode(buf);
            var t2 = c2.decode(buf);
            var t3 = c3.decode(buf);
            var t4 = c4.decode(buf);
            var t5 = c5.decode(buf);
            return ctor.apply(t1, t2, t3, t4, t5, c6.decode(buf));
        });
    }

    interface CodecOperation<B, S, T> {
        StreamCodec<B, T> apply(StreamCodec<B, S> codec);
    }

    interface Function2<A, B, R> {
        R apply(A a, B b);
    }

    interface Function3<A, B, C, R> {
        R apply(A a, B b, C c);
    }

    interface Function4<A, B, C, D, R> {
        R apply(A a, B b, C c, D d);
    }

    interface Function5<A, B, C, D, E, R> {
        R apply(A a, B b, C c, D d, E e);
    }

    interface Function6<A, B, C, D, E, F, R> {
        R apply(A a, B b, C c, D d, E e, F f);
    }
}
