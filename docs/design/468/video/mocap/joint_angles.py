"""Read joint flexion from timestamped body landmark frames."""

import numpy as np


def angles(frames, proximal):
    flex = []
    for frame in frames:
        landmarks = frame["joints"]
        arm = [landmarks.get(str(index)) for index in (proximal, proximal + 2, proximal + 4)]
        if any(joint is None or joint[3] < 0.7 for joint in arm):
            flex.append(np.nan)
            continue
        near, middle, far = np.array(arm)[:, :3]
        upper, lower = middle - near, far - middle
        cosine = np.dot(upper, lower) / (np.linalg.norm(upper) * np.linalg.norm(lower))
        flex.append(np.degrees(np.arccos(np.clip(cosine, -1.0, 1.0))))
    return np.array(flex)
