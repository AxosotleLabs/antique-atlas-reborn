package net.axolabs.antique_atlas_reborn.client.belt;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Физика кольца с книгой — двойной маятник (Верле) в координатах торса, в пикселях модели:
 * точка 0 — верх кольца у спины, 1 — низ кольца, 2 — книга. Кольцо лёгкое и качается само, книга тяжелее и отстаёт от него.
 * Торс по рысканью — подвижная система отсчёта: когда игрок идёт или поворачивается, точки отстают и заносятся.
 * Сквозь спину (z < backZ) ни одна точка не проходит. twist — закрутка книги на поворотах, только от спины наружу.
 */
public final class AtlasBeltSwing {
    public static final float BACK_Z = AtlasBeltModel.PIVOT_Z + AtlasBeltModel.RING / 2;
    private static final float BOOK_LENGTH = 3.0F;

    private static final float GRAVITY = 0.09F;
    private static final float RING_DAMPING = 0.8F;
    private static final float BOOK_DAMPING = 0.7F;
    // какая доля хода торса передаётся точкам: без этого при ходьбе маятник сходит с ума
    private static final float INERTIA = 0.2F;
    private static final float MAX_SHIFT = 0.35F;
    private static final int ITERATIONS = 4;
    private static final int MAX_CATCH_UP = 5;

    // нога, уходя назад, отодвигает книгу и держит её, пока игрок идёт
    private static final float LEG_RELEASE = 0.92F;

    private static final float TWIST_DRIVE = 0.5F;
    private static final float TWIST_STIFFNESS = 0.12F;
    private static final float TWIST_DAMPING = 0.3F;
    private static final float MAX_TWIST = 0.6F;

    private static final Map<LivingEntity, AtlasBeltSwing> SWINGS = new WeakHashMap<>();

    private final Vector3f[] points = new Vector3f[3];
    private final Vector3f[] previous = new Vector3f[3];
    private final Vector3f[] last = new Vector3f[3];
    private final float[] lengths = {AtlasBeltModel.RING_HEIGHT, BOOK_LENGTH};
    private final float[] damping = {0, RING_DAMPING, BOOK_DAMPING};
    private float twist, twistO, twistSpeed;
    private float leg, legO;
    private float backZ = BACK_Z;
    private int lastTick = Integer.MIN_VALUE;


    private AtlasBeltSwing() {
        var y = 0.0F;
        for (int i = 0; i < 3; i++) {
            if (i > 0) y += lengths[i - 1];
            points[i] = anchor().add(0, y, 0);
            previous[i] = new Vector3f(points[i]);
            last[i] = new Vector3f(points[i]);
        }
    }

    public static AtlasBeltSwing of(LivingEntity entity, float bodyPitch, float legPitch, float backOffset) {
        var swing = SWINGS.computeIfAbsent(entity, e -> new AtlasBeltSwing());
        swing.backZ = BACK_Z + backOffset;
        swing.update(entity, bodyPitch, legPitch);
        return swing;
    }

    /** Точка 0 — верх кольца, 1 — низ кольца, 2 — книга; между прошлым и текущим тиком, в пикселях торса. */
    public Vector3f point(int i, float partialTick, Vector3f out) {
        return out.set(last[i]).lerp(points[i], partialTick);
    }

    public float twist(float partialTick) { return Mth.lerp(partialTick, twistO, twist); }

    public float leg(float partialTick) { return Mth.lerp(partialTick, legO, leg); }

    private static Vector3f anchor() {
        return new Vector3f(AtlasBeltModel.PIVOT_X, AtlasBeltModel.PIVOT_Y, BACK_Z);
    }

    private void update(LivingEntity entity, float bodyPitch, float legPitch) {
        var tick = entity.tickCount;
        if (tick == lastTick) return;
        var steps = tick - lastTick;
        lastTick = tick;
        if (steps < 0 || steps > MAX_CATCH_UP) steps = 1;
        for (int i = 0; i < steps; i++) step(entity, bodyPitch, legPitch);
    }

    private void step(LivingEntity entity, float bodyPitch, float legPitch) {
        for (int i = 0; i < 3; i++) last[i].set(points[i]);

        var yaw = entity.yBodyRot * Mth.DEG_TO_RAD;
        var dx = entity.getX() - entity.xo;
        var dy = entity.getY() - entity.yo;
        var dz = entity.getZ() - entity.zo;
        // смещение торса за тик в его же осях, в пикселях: вперёд — это -Z модели, влево — +X
        var forward = clampShift((float) (-dx * Mth.sin(yaw) + dz * Mth.cos(yaw)) * 16);
        var left = clampShift((float) (dx * Mth.cos(yaw) + dz * Mth.sin(yaw)) * 16);
        var up = clampShift((float) dy * 16);
        var turn = Mth.wrapDegrees(entity.yBodyRot - entity.yBodyRotO) * Mth.DEG_TO_RAD;
        var cos = Mth.cos(turn * INERTIA);
        var sin = Mth.sin(turn * INERTIA);

        // мир неподвижен, двигается торс: точки сдвигаются против его хода и поворота
        for (int i = 1; i < 3; i++) {
            shiftFrame(points[i], forward, left, up, cos, sin);
            shiftFrame(previous[i], forward, left, up, cos, sin);
        }

        // тяжесть вниз по миру: при наклоне торса (присед) она в его осях уходит к спине
        var gy = Mth.cos(bodyPitch) * GRAVITY;
        var gz = -Mth.sin(bodyPitch) * GRAVITY;
        for (int i = 1; i < 3; i++) {
            var p = points[i];
            var vx = (p.x - previous[i].x) * damping[i];
            var vy = (p.y - previous[i].y) * damping[i];
            var vz = (p.z - previous[i].z) * damping[i];
            previous[i].set(p);
            p.add(vx, vy + gy, vz + gz);
        }

        points[0].set(anchor()).z = backZ;
        for (int k = 0; k < ITERATIONS; k++) {
            keepLength(0, 1);
            keepLength(1, 2);
            for (int i = 1; i < 3; i++) {
                if (points[i].z < backZ) points[i].z = backZ;
            }
        }

        legO = leg;
        leg = Math.max(Math.max(0, legPitch), leg * LEG_RELEASE);

        twistO = twist;
        twistSpeed = (twistSpeed + Math.abs(turn) * TWIST_DRIVE - twist * TWIST_STIFFNESS) * (1 - TWIST_DAMPING);
        twist += twistSpeed;
        if (twist < 0) {
            twist = 0;
            if (twistSpeed < 0) twistSpeed *= -0.3F;
        }
        twist = Math.min(twist, MAX_TWIST);
    }

    private static float clampShift(float shift) {
        return Mth.clamp(shift * INERTIA, -MAX_SHIFT, MAX_SHIFT);
    }

    private static void shiftFrame(Vector3f p, float forward, float left, float up, float cos, float sin) {
        var x = p.x - left;
        var z = p.z + forward;
        // поворот торса вокруг вертикали: в его осях мир крутится обратно
        p.set(x * cos - z * sin, p.y + up, x * sin + z * cos);
    }

    private void keepLength(int a, int b) {
        var pa = points[a];
        var pb = points[b];
        var dx = pb.x - pa.x;
        var dy = pb.y - pa.y;
        var dz = pb.z - pa.z;
        var length = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 1.0E-4F) return;
        var diff = (length - lengths[a]) / length;
        if (a == 0) {
            pb.sub(dx * diff, dy * diff, dz * diff);
        } else {
            // кольцо легче книги — двигается сильнее
            pa.add(dx * diff * 0.7F, dy * diff * 0.7F, dz * diff * 0.7F);
            pb.sub(dx * diff * 0.3F, dy * diff * 0.3F, dz * diff * 0.3F);
        }
    }
}
