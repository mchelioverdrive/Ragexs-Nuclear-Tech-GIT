package com.hbm.entity.mob.clover;

/**
 * The shared articulated anatomy in unscaled blocks, with +Y up and +Z forward.
 * Both the server's hit regions and the client's model derive their pivots from
 * this pose. A pose is owned by its caller and can be reused for every update.
 */
public final class CloverPose {
    public static final class Joint {
        public static final int PELVIS = 0, SPINE = 1, CHEST = 2, NECK = 3, HEAD = 4, MUZZLE = 5;
        public static final int LEFT_SHOULDER = 6, LEFT_ELBOW = 7, LEFT_WRIST = 8, LEFT_HAND = 9;
        public static final int RIGHT_SHOULDER = 10, RIGHT_ELBOW = 11, RIGHT_WRIST = 12, RIGHT_HAND = 13;
        public static final int LEFT_HIP = 14, LEFT_KNEE = 15, LEFT_ANKLE = 16, LEFT_FOOT = 17;
        public static final int RIGHT_HIP = 18, RIGHT_KNEE = 19, RIGHT_ANKLE = 20, RIGHT_FOOT = 21;
        public static final int TAIL_BASE = 22, TAIL_1 = 23, TAIL_2 = 24, TAIL_3 = 25, TAIL_4 = 26, TAIL_5 = 27;
        public static final int TAIL_LEFT = 28, TAIL_CENTER = 29, TAIL_RIGHT = 30;
        public static final int LEFT_FEEDING_BASE = 31, LEFT_FEEDING_ELBOW = 32, LEFT_FEEDING_TIP = 33;
        public static final int RIGHT_FEEDING_BASE = 34, RIGHT_FEEDING_ELBOW = 35, RIGHT_FEEDING_TIP = 36;
        public static final int COUNT = 37;
        private Joint() {}
    }

    public enum Region {
        HEAD(Joint.HEAD, Joint.MUZZLE, 8),
        NECK(Joint.NECK, Joint.HEAD, 5.5),
        CHEST(Joint.SPINE, Joint.CHEST, 12),
        ABDOMEN(Joint.PELVIS, Joint.SPINE, 7),
        PELVIS(Joint.LEFT_HIP, Joint.RIGHT_HIP, 5),
        LEFT_UPPER_ARM(Joint.LEFT_SHOULDER, Joint.LEFT_ELBOW, 5.5),
        RIGHT_UPPER_ARM(Joint.RIGHT_SHOULDER, Joint.RIGHT_ELBOW, 5.5),
        LEFT_LOWER_ARM(Joint.LEFT_ELBOW, Joint.LEFT_WRIST, 3.8),
        RIGHT_LOWER_ARM(Joint.RIGHT_ELBOW, Joint.RIGHT_WRIST, 3.8),
        LEFT_HAND(Joint.LEFT_WRIST, Joint.LEFT_HAND, 5.8),
        RIGHT_HAND(Joint.RIGHT_WRIST, Joint.RIGHT_HAND, 5.8),
        LEFT_THIGH(Joint.LEFT_HIP, Joint.LEFT_KNEE, 5.5),
        RIGHT_THIGH(Joint.RIGHT_HIP, Joint.RIGHT_KNEE, 5.5),
        LEFT_LOWER_LEG(Joint.LEFT_KNEE, Joint.LEFT_ANKLE, 3.9),
        RIGHT_LOWER_LEG(Joint.RIGHT_KNEE, Joint.RIGHT_ANKLE, 3.9),
        LEFT_FOOT(Joint.LEFT_ANKLE, Joint.LEFT_FOOT, 4.7),
        RIGHT_FOOT(Joint.RIGHT_ANKLE, Joint.RIGHT_FOOT, 4.7),
        TAIL_SEGMENT_1(Joint.TAIL_BASE, Joint.TAIL_1, 4.7),
        TAIL_SEGMENT_2(Joint.TAIL_1, Joint.TAIL_2, 3.8),
        TAIL_SEGMENT_3(Joint.TAIL_2, Joint.TAIL_3, 3.1),
        TAIL_SEGMENT_4(Joint.TAIL_3, Joint.TAIL_4, 2.3),
        TAIL_SEGMENT_5(Joint.TAIL_4, Joint.TAIL_5, 1.6),
        TAIL_LEFT(Joint.TAIL_5, Joint.TAIL_LEFT, 1.25),
        TAIL_CENTER(Joint.TAIL_5, Joint.TAIL_CENTER, 1.25),
        TAIL_RIGHT(Joint.TAIL_5, Joint.TAIL_RIGHT, 1.25),
        LEFT_FEEDING_UPPER(Joint.LEFT_FEEDING_BASE, Joint.LEFT_FEEDING_ELBOW, 2.4),
        LEFT_FEEDING_LOWER(Joint.LEFT_FEEDING_ELBOW, Joint.LEFT_FEEDING_TIP, 1.9),
        RIGHT_FEEDING_UPPER(Joint.RIGHT_FEEDING_BASE, Joint.RIGHT_FEEDING_ELBOW, 2.4),
        RIGHT_FEEDING_LOWER(Joint.RIGHT_FEEDING_ELBOW, Joint.RIGHT_FEEDING_TIP, 1.9);

        public final int start, end;
        public final double radius;
        Region(int start, int end, double radius) {
            this.start = start;
            this.end = end;
            this.radius = radius;
        }
    }

    private static final Region[] REGIONS = Region.values();

    public final double[] x = new double[Joint.COUNT], y = new double[Joint.COUNT], z = new double[Joint.COUNT];
    public double jawOpening, sacInflationLeft, sacInflationRight, digitCurlLeft, digitCurlRight;
    private double yawCos, yawSin, scale;
    private double pitch, roll, turn;

    public void update(EntityClover entity, float partial) {
        scale = entity.getCreatureScale();
        double yaw = Math.toRadians(entity.prevRotationYaw + wrap(entity.rotationYaw - entity.prevRotationYaw) * partial);
        yawCos = Math.cos(yaw);
        yawSin = Math.sin(yaw);
        double age = entity.worldObj.getTotalWorldTime() + partial - 1;
        double phase = entity.getGaitPhase(partial);
        double stride = entity.getGaitAmount();
        int behavior = entity.getBehavior();
        int action = entity.getAction();
        double actionAge = Math.max(0, entity.getActionAge() + partial - 1);
        double stateAge = Math.max(0, entity.getBehaviorAge() + partial - 1);
        double agitation = entity.getAgitation();
        double swimming = behavior == 1 ? 1 : behavior == 2 ? 1 - smooth(stateAge / 65) : 0;
        double down = behavior == 13 ? smooth(stateAge / 36) : behavior == 14 ? 1 - smooth(stateAge / 90)
            : behavior == 15 ? entity.getDeathStartDown() + (1 - entity.getDeathStartDown()) * smooth(stateAge / 55) : 0;
        double pain = behavior == 11 ? pulse(stateAge, 25) : 0;
        double stagger = behavior == 12 ? pulse(stateAge, 48) : 0;
        int region = entity.getHitRegion();
        Region hit = region >= 0 && region < REGIONS.length ? REGIONS[region] : null;
        double recoil = Math.max(pain, stagger * 0.65);
        double headRecoil = hit == Region.HEAD || hit == Region.NECK ? recoil : 0;
        double torsoRecoil = hit == Region.CHEST || hit == Region.ABDOMEN || hit == Region.PELVIS ? recoil : 0;
        double leftArmRecoil = hit == Region.LEFT_UPPER_ARM || hit == Region.LEFT_LOWER_ARM || hit == Region.LEFT_HAND ? recoil : 0;
        double rightArmRecoil = hit == Region.RIGHT_UPPER_ARM || hit == Region.RIGHT_LOWER_ARM || hit == Region.RIGHT_HAND ? recoil : 0;
        double leftLegRecoil = hit == Region.LEFT_THIGH || hit == Region.LEFT_LOWER_LEG || hit == Region.LEFT_FOOT ? recoil : 0;
        double rightLegRecoil = hit == Region.RIGHT_THIGH || hit == Region.RIGHT_LOWER_LEG || hit == Region.RIGHT_FOOT ? recoil : 0;
        double tailRecoil = hit != null && region >= Region.TAIL_SEGMENT_1.ordinal() && region <= Region.TAIL_RIGHT.ordinal() ? recoil : 0;
        double feedingRecoil = hit == Region.LEFT_FEEDING_UPPER || hit == Region.LEFT_FEEDING_LOWER
            || hit == Region.RIGHT_FEEDING_UPPER || hit == Region.RIGHT_FEEDING_LOWER ? recoil : 0;
        double roar = action == 1 ? pulse(actionAge, 65) : 0;
        double stomp = action == 2 ? smooth(actionAge / 10) * (1 - smooth((actionAge - 10) / 8)) : 0;
        double swipe = action == 3 ? pulse(actionAge, 40) : 0;
        double bite = action == 4 ? pulse(actionAge, 30) : 0;
        double sweep = action == 5 ? pulse(actionAge, 52) : 0;
        double shed = action == 6 ? pulse(actionAge, 54) : 0;
        double scratch = behavior == 9 ? Math.sin(stateAge * 0.13) * smooth(stateAge / 16) : 0;
        double feeding = behavior == 10 ? pulse(stateAge, 90) : 0;
        double breathe = Math.sin(age * 0.064);
        double rear = roar * 0.4 + stomp * 0.13 + bite * -0.16;
        stride *= (1 - swimming) * (1 - down);

        // The pelvis is the root of the torso. The chest receives its parent's
        // rotation, plus flexion of the spine. Feet are solved back from planted
        // targets through the knee/elbow to the corresponding hip/shoulder.
        pitch = rear - swimming * 0.76 - pain * 0.16 - torsoRecoil * 0.19 - down * 0.80;
        roll = stride * Math.sin(phase) * 0.06 + stagger * Math.sin(age * 0.25) * 0.22
            + scratch * 0.15 + shed * Math.sin(age * 0.5) * 0.08 + down * 0.19
            + (leftArmRecoil - rightArmRecoil + leftLegRecoil - rightLegRecoil) * 0.10;
        turn = Math.sin(age * 0.025) * (0.025 + agitation * 0.03) + stepTurn(entity) * 0.12;
        put(Joint.PELVIS, stride * Math.sin(phase) * 1.3, 35 + breathe * 0.45
            + stride * Math.cos(phase * 2) * 0.9 - down * 22 - swimming * 30, -15);
        torso(Joint.SPINE, Joint.PELVIS, 0, 11, 6);
        torso(Joint.CHEST, Joint.SPINE, 0, 11 + breathe * 0.45, 8);
        torso(Joint.NECK, Joint.CHEST, 0, 7, 7);

        double search = behavior == 4 || behavior == 0 ? Math.sin(age * 0.032) * 0.43 : Math.sin(age * 0.021) * 0.12;
        double neckYaw = search * 0.55 + headRecoil * Math.sin(age * 0.27) * 0.19;
        double neckPitch = roar * 0.14 + headRecoil * 0.28 - bite * 0.17;
        torso(Joint.HEAD, Joint.NECK, Math.sin(neckYaw) * 6, 3 + Math.sin(neckPitch) * 6,
            Math.cos(neckYaw) * Math.cos(neckPitch) * 6);
        double angle = turn + search + (pain * 0.16 + headRecoil * 0.35) * Math.sin(age * 0.5);
        double tilt = roar * 0.42 - bite * 0.46 - down * 0.55 + headRecoil * 0.46 + Math.sin(age * 0.043) * 0.055;
        offset(Joint.MUZZLE, Joint.HEAD, Math.sin(angle) * Math.cos(tilt) * 9,
            Math.sin(tilt) * 9, Math.cos(angle) * Math.cos(tilt) * 9);
        jawOpening = 0.045 + roar * 0.95 + bite * 0.78 + pain * 0.24 + down * 0.18;
        sacInflationLeft = 1 + 0.14 * breathe + roar * 0.8 + pain * 0.14;
        sacInflationRight = 1 + 0.14 * Math.sin(age * 0.064 + 0.38) + roar * 0.76 + pain * 0.14;
        digitCurlLeft = 0.18 + swipe * 0.7 + stomp * 0.45 + swimming * 0.6;
        digitCurlRight = 0.18 + swimming * 0.6 + down * 0.3;

        placeFore(entity, true, phase, stride, swimming, down, swipe, stomp, leftArmRecoil);
        placeFore(entity, false, phase + Math.PI, stride, swimming, down, 0, 0, rightArmRecoil);
        placeHind(entity, true, phase + Math.PI * 0.83, stride, swimming, down, leftLegRecoil);
        placeHind(entity, false, phase + Math.PI * 1.83, stride, swimming, down, rightLegRecoil);

        // A travelling lateral wave passes independently down the tail.
        torso(Joint.TAIL_BASE, Joint.PELVIS, 0, -1, -7);
        for (int i = 0; i < 5; i++) {
            int parent = Joint.TAIL_BASE + i;
            double bend = turn * (i + 1) + Math.sin(age * (0.078 + swimming * 0.095) - i * 0.61)
                * (0.12 + stride * 0.15 + swimming * 0.45) + sweep * (i + 1) * 0.25 + tailRecoil * Math.sin(stateAge * 0.26 - i * 0.65) * 0.43;
            double trailingPitch = 0.1 + swimming * 0.07 + down * -0.12 + Math.sin(age * 0.055 - i * 0.8) * 0.07;
            double length = 11 - i * 0.8;
            offset(parent + 1, parent, Math.sin(bend) * Math.cos(trailingPitch) * length,
                -Math.sin(trailingPitch) * length, -Math.cos(bend) * Math.cos(trailingPitch) * length);
        }
        double tailAngle = Math.atan2(x[Joint.TAIL_5] - x[Joint.TAIL_4], z[Joint.TAIL_4] - z[Joint.TAIL_5]);
        for (int i = -1; i <= 1; i++) {
            double fork = tailAngle + i * (0.5 + Math.sin(age * 0.18 + i) * 0.09);
            offset(Joint.TAIL_CENTER + i, Joint.TAIL_5, Math.sin(fork) * 7, (i == 0 ? 0 : 1.8) + Math.sin(age * 0.09 + i),
                -Math.cos(fork) * 7);
        }

        for (int side = -1; side <= 1; side += 2) {
            int base = side > 0 ? Joint.LEFT_FEEDING_BASE : Joint.RIGHT_FEEDING_BASE;
            torso(base, Joint.SPINE, side * 5, -2.5, 5);
            double flex = Math.sin(age * 0.07 + side * 1.3) + feedingRecoil * 2;
            offset(base + 1, base, side * (2 + 2 * feeding), -8 - 6 * feeding + flex, 2 + flex);
            offset(base + 2, base + 1, side * (-1 + 3 * feeding), -5 - 8 * feeding, 4 + 7 * feeding + flex * 2);
        }
    }

    private void placeFore(EntityClover entity, boolean left, double phase, double stride, double swim, double down, double swipe, double stomp, double recoil) {
        int shoulder = left ? Joint.LEFT_SHOULDER : Joint.RIGHT_SHOULDER;
        int sign = left ? 1 : -1;
        torso(shoulder, Joint.CHEST, sign * 13, 1, 0);
        double px = sign * (17 + swipe * 15 + down * 4 + recoil * 5);
        double pz = 17 + footTravel(phase) * stride + swipe * 22 + down * 25;
        double py = 4 + Math.max(0, Math.sin(phase)) * stride * 7 + 19 * swipe + stomp * 19 + recoil * 9;
        py += swim * (-12 + Math.sin(phase) * 5);
        pz -= swim * 22;
        if (swim < 0.1 && down < 0.2) py += footRise(entity, px, pz);
        put(shoulder + 2, px, py, pz);
        // The elbow bends rearwards and out rather than like a humanoid knee.
        solve(shoulder, shoulder + 1, shoulder + 2, 30, 29, sign * 0.65, 0, -0.8);
        offset(shoulder + 3, shoulder + 2, sign * 1.5, -2 + swim * 2.5, 5);
    }

    private void placeHind(EntityClover entity, boolean left, double phase, double stride, double swim, double down, double recoil) {
        int hip = left ? Joint.LEFT_HIP : Joint.RIGHT_HIP;
        int sign = left ? 1 : -1;
        torso(hip, Joint.PELVIS, sign * 6, -1, 0);
        double px = sign * (10 + down * 5 + recoil * 3);
        double pz = -24 + footTravel(phase) * stride - swim * 11 - down * 16;
        double py = 3 + Math.max(0, Math.sin(phase)) * stride * 5 + swim * (-7 + Math.sin(phase) * 4) + recoil * 6;
        if (swim < 0.1 && down < 0.2) py += footRise(entity, px, pz);
        put(hip + 2, px, py, pz);
        solve(hip, hip + 1, hip + 2, 20, 18, sign * 0.7, 0, 0.65);
        offset(hip + 3, hip + 2, sign * 0.9, -1.7 + swim, 5);
    }

    /** Two-link geometric inverse kinematics with a preferred anatomical bend. */
    private void solve(int root, int middle, int end, double upper, double lower, double bx, double by, double bz) {
        double dx = x[end] - x[root], dy = y[end] - y[root], dz = z[end] - z[root];
        double distance = Math.max(0.001, Math.sqrt(dx * dx + dy * dy + dz * dz));
        dx /= distance;
        dy /= distance;
        dz /= distance;
        double reach = Math.max(Math.abs(upper - lower) + 0.1, Math.min(upper + lower - 0.1, distance));
        if (reach != distance) offset(end, root, dx * reach, dy * reach, dz * reach);
        double along = (upper * upper - lower * lower + reach * reach) / (2 * reach);
        double lift = Math.sqrt(Math.max(0, upper * upper - along * along));
        double dot = bx * dx + by * dy + bz * dz;
        bx -= dot * dx;
        by -= dot * dy;
        bz -= dot * dz;
        double norm = Math.max(0.001, Math.sqrt(bx * bx + by * by + bz * bz));
        offset(middle, root, dx * along + bx * lift / norm, dy * along + by * lift / norm, dz * along + bz * lift / norm);
    }

    /** Sample only the nearby loaded column. Never initiate generation for a foot target. */
    private double footRise(EntityClover entity, double px, double pz) {
        int bx = floor(entity.posX + (px * yawCos - pz * yawSin) * scale);
        int bz = floor(entity.posZ + (px * yawSin + pz * yawCos) * scale);
        int baseY = floor(entity.posY);
        int limit = Math.max(2, Math.min(6, (int)Math.ceil(4 * scale)));
        if (baseY < 1 || baseY >= entity.worldObj.getHeight() - limit ||
            !entity.worldObj.getChunkProvider().chunkExists(bx >> 4, bz >> 4)) return 0;
        for (int by = baseY + limit; by >= Math.max(0, baseY - limit); by--) {
            if (entity.worldObj.getBlock(bx, by, bz).getMaterial().blocksMovement())
                return (by + 1 - entity.posY) / scale;
        }
        return 0;
    }

    private void torso(int joint, int parent, double ox, double oy, double oz) {
        double a = oy * Math.cos(pitch) + oz * Math.sin(pitch);
        double b = oz * Math.cos(pitch) - oy * Math.sin(pitch);
        double c = ox * Math.cos(roll) - a * Math.sin(roll);
        a = ox * Math.sin(roll) + a * Math.cos(roll);
        offset(joint, parent, c * Math.cos(turn) + b * Math.sin(turn), a, b * Math.cos(turn) - c * Math.sin(turn));
    }

    private void put(int joint, double px, double py, double pz) {
        x[joint] = px;
        y[joint] = py;
        z[joint] = pz;
    }

    private void offset(int joint, int parent, double dx, double dy, double dz) {
        put(joint, x[parent] + dx, y[parent] + dy, z[parent] + dz);
    }

    public double worldX(EntityClover entity, int joint) {
        return entity.posX + (x[joint] * yawCos - z[joint] * yawSin) * scale;
    }

    public double worldY(EntityClover entity, int joint) {
        return entity.posY + y[joint] * scale;
    }

    public double worldZ(EntityClover entity, int joint) {
        return entity.posZ + (x[joint] * yawSin + z[joint] * yawCos) * scale;
    }

    /** The stance leg travels backwards at world velocity while the body passes over it. */
    private static double footTravel(double phase) {
        double cycle = phase - Math.floor(phase / (Math.PI * 2)) * Math.PI * 2;
        return cycle < Math.PI ? -Math.cos(cycle) * Math.PI * 1.75 : (Math.PI * 1.5 - cycle) * 3.5;
    }

    private static double stepTurn(EntityClover entity) {
        return Math.max(-1, Math.min(1, wrap(entity.rotationYaw - entity.prevRotationYaw) / 12));
    }

    private static double smooth(double progress) {
        double t = Math.max(0, Math.min(1, progress));
        return t * t * (3 - 2 * t);
    }

    private static double pulse(double time, double duration) {
        return smooth(time / (duration * 0.3)) * (1 - smooth((time - duration * 0.62) / (duration * 0.38)));
    }

    private static float wrap(float degrees) {
        return net.minecraft.util.MathHelper.wrapAngleTo180_float(degrees);
    }

    private static int floor(double value) {
        return net.minecraft.util.MathHelper.floor_double(value);
    }
}
