package com.synapmc;

import java.util.List;

public interface RoundedRectAccess {
    double synapmc$getCornerRadius();
    void synapmc$setCornerRadius(double radius);
    int synapmc$getRoundedCorners();
    void synapmc$setRoundedCorners(int corners);
    List<BoxBorder> synapmc$getBorders();
    default Object roundCorners(double amount) { return roundCorners(amount,null); }
    default Object roundCorners(double amount,int[] corners) {
        RoundedRects.validate(amount);
        int mask=RoundedRects.cornerMask(corners);
        synapmc$setCornerRadius(amount);
        synapmc$setRoundedCorners(mask);
        return this;
    }
}
