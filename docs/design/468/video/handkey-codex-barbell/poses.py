"""Interpolate exercise values between original, explicitly placed key poses."""
import math


FPS = 24


def sample(keyframes):
    frames = []
    for (first, a), (last, b) in zip(keyframes, keyframes[1:]):
        for frame in range(first, last):
            time = (frame - first) / (last - first)
            ease = (1 - math.cos(math.pi * time)) / 2
            frames.append(a + (b - a) * ease)
    return frames


# Grip settled high, lower to the chest, brief pause, press, settle high.
CLOSE_GRIP = [(1, 1.0), (11, 1.0), (51, 0.0), (58, 0.0), (87, 1.0), (97, 1.0)]

# Start with softly bent elbows, curl, briefly hold, then control the return.
BARBELL_CURL = [(1, 9.0), (10, 9.0), (41, 118.0), (50, 118.0), (88, 9.0), (97, 9.0)]
