package net.axolabs.antique_atlas_reborn.client;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * Четыре сабтайла вокруг узла сетки:
 * 0 1
 * 2 3
 */
public class SubTileQuartet implements Iterable<SubTile> {
    private final SubTile[] array;
    // итератор переиспользуется: квартет обходится каждый кадр и никогда не вложенно
    private final Cursor cursor = new Cursor();


    public SubTileQuartet(SubTile a, SubTile b, SubTile c, SubTile d) {
        this.array = new SubTile[]{a, b, c, d};
    }

    public SubTile get(int i) {
        return array[i];
    }

    public int size() {
        return array.length;
    }

    /**
     * Координаты левого верхнего сабтайла, остальные — относительно него.
     */
    public void setCoords(int x, int y) {
        array[0].x = x;
        array[0].y = y;
        array[1].x = x + 1;
        array[1].y = y;
        array[2].x = x;
        array[2].y = y + 1;
        array[3].x = x + 1;
        array[3].y = y + 1;
    }

    @Override
    public Iterator<SubTile> iterator() {
        cursor.index = 0;
        return cursor;
    }

    private final class Cursor implements Iterator<SubTile> {
        private int index;

        @Override
        public boolean hasNext() {
            return index < array.length;
        }

        @Override
        public SubTile next() {
            if (index >= array.length) throw new NoSuchElementException();
            return array[index++];
        }
    }
}
