package com.heirs.core.dungeon;

/**
 * Форма комнаты внутри её прямоугольного bbox. Комнаты разных форм дают подземелью
 * визуальное разнообразие, но по-прежнему не пересекаются по bbox и соединяются коридорами.
 */
public enum RoomShape {
    RECTANGLE {
        @Override
        public boolean contains(int x, int y, int width, int height) {
            return true;
        }
    },
    ROUND {
        @Override
        public boolean contains(int x, int y, int width, int height) {
            double centerX = (width - 1) / 2.0;
            double centerY = (height - 1) / 2.0;
            double radiusX = Math.max(1.0, width / 2.0);
            double radiusY = Math.max(1.0, height / 2.0);
            double nx = (x - centerX) / radiusX;
            double ny = (y - centerY) / radiusY;
            return nx * nx + ny * ny <= 1.0;
        }
    },
    CROSS {
        @Override
        public boolean contains(int x, int y, int width, int height) {
            int centerX = width / 2;
            int centerY = height / 2;
            int armX = Math.max(1, width / 3);
            int armY = Math.max(1, height / 3);
            return Math.abs(x - centerX) <= armX || Math.abs(y - centerY) <= armY;
        }
    },
    L_SHAPE {
        @Override
        public boolean contains(int x, int y, int width, int height) {
            // Вырезаем верхний правый квадрант; центр и нижняя/левая части остаются.
            return !(x >= width / 2 && y < height / 2);
        }
    },
    PILLARED {
        @Override
        public boolean contains(int x, int y, int width, int height) {
            if (width < 7 || height < 7) {
                return true;
            }
            boolean pillar = (x == 2 || x == width - 3) && (y == 2 || y == height - 3);
            return !pillar;
        }
    };

    /** Лежит ли локальная клетка {@code (x, y)} внутри формы комнаты. */
    public abstract boolean contains(int x, int y, int width, int height);
}
