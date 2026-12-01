# TrainPilot #468 visual technique review

## Eredmény a képcserék után

Az `ed29bbc2` commit 15 új állóképét az első értékelést végző agent visszaellenőrizte és elfogadta. Az eredmény 135 elfogadható állókép és 5 bizonytalan. Mind a 140 WebP dekódolható, és a fájlok SHA-256 lenyomata egyezik a manifesttel.

Javított azonosítók: `barbell-floor-press`, `bear-crawl`, `bird-dog`, `db-chest-fly`, `diamond-pushup`, `face-pull`, `farmer-carry`, `kb-halo`, `band-face-pull`, `pec-deck`, `pendlay-row`, `preacher-curl`, `scapular-pullup`, `side-plank`, `single-leg-seated-curl`.

További ellenőrzésre vár a `machine-chest-press`, a `bench-press`, az `incline-bench-press`, a `standing-calf-raise` és a `hip-adduction-machine`. A részletes megfigyeléseket az alábbi táblázat tartalmazza. A teljes mozgáspálya és az emberi szakmai elfogadás külön lépés.

## Képenkénti értékelés a javítás előtti állapotról

Draft PR #471, source `307d3fcb4b2eefb5dd02b962ff00976bfd91b0bc`. All 140 WebPs were visually inspected in manifest order, with full-resolution inspection of ambiguous poses and equipment. All 140 asset hashes matched the manifest, with no duplicate hashes.

**120 pass, 12 defects, 8 uncertain.** Pass indicates a plausible and identifiable still pose. A still can assess the depicted position and visible equipment, while the dynamic path, control, direction, cadence and range require motion.

| # | Exercise ID | Verdict | Visual observation and correction where applicable |
| ---: | --- | --- | --- |
| 1 | `db-squat` | Megfelel / Pass | Two dumbbells at sides, planted stance and plausible squat depth. |
| 2 | `db-floor-press` | Megfelel / Pass | Supine on floor, two dumbbells stacked over shoulders in top phase. |
| 3 | `one-arm-row` | Megfelel / Pass | Stable hand/knee support and dumbbell near working hip. |
| 4 | `rdl` | Megfelel / Pass | Slight knee bend, hip hinge and close bar at shin level. |
| 5 | `db-curl` | Megfelel / Pass | Supinated grip, weights curled with elbows near sides. |
| 6 | `reverse-lunge` | Megfelel / Pass | Valid split stance with front foot planted and rear knee close to floor. Travel direction needs motion. |
| 7 | `db-ohp` | Megfelel / Pass | Two dumbbells, plausible standing overhead lockout. |
| 8 | `barbell-row` | Megfelel / Pass | Loaded bar at abdomen and elbows back in plausible bent-over row. |
| 9 | `pushup` | Megfelel / Pass | Hands and toes support a coherent lower push-up position. |
| 10 | `oh-triceps` | Megfelel / Pass | Two hands cup one dumbbell overhead, plausible extension finish. |
| 11 | `crunch` | Megfelel / Pass | Shoulder blades clear floor with feet planted and torso still reclined. |
| 12 | `plank` | Megfelel / Pass | Forearms and toes support the body line. |
| 13 | `goblet-squat` | Megfelel / Pass | Dumbbell held vertically at chest with a stable squat base. |
| 14 | `bulgarian-split-squat` | Megfelel / Pass | Rear foot on bench, front foot planted and dumbbells at sides. |
| 15 | `db-pullover` | Megfelel / Pass | Two hands cup one dumbbell behind head while torso is supported. |
| 16 | `lateral-raise` | Megfelel / Pass | Bilateral raise near shoulder height with slight elbow bend. |
| 17 | `hammer-curl` | Megfelel / Pass | Neutral-grip dumbbells and elbows by sides. |
| 18 | `close-pushup` | Megfelel / Pass | Hands distinctly closer than shoulders, elbows near torso. |
| 19 | `leg-press` | Megfelel / Pass | Both soles supported by sled platform, back and pelvis on pad. |
| 20 | `machine-chest-press` | Bizonytalan / Uncertain | Near press lever looks attached to a rigid tower crossmember at handle height and to a floor pivot. Show the machine from an angle that resolves one hinge per arm and a visible load linkage. |
| 21 | `lat-pulldown` | Megfelel / Pass | Overhand bar in front of upper chest with thighs under restraints. |
| 22 | `seated-cable-row` | Megfelel / Pass | Taut connection, both hands on handle and both feet braced. |
| 23 | `leg-curl` | Megfelel / Pass | Prone bent knees with roller behind distal calves and hips supported. |
| 24 | `machine-shoulder-press` | Megfelel / Pass | Both lever grips overhead with back supported. |
| 25 | `cable-triceps` | Megfelel / Pass | High cable and short straight bar with elbows near sides in the pushdown finish. |
| 26 | `cable-curl` | Megfelel / Pass | Low cable and supinated hands with elbows near torso. |
| 27 | `bodyweight-squat` | Megfelel / Pass | Planted squat stance, knees in line with toes. |
| 28 | `glute-bridge` | Megfelel / Pass | Lifted pelvis, bent knees and heels planted. |
| 29 | `dead-bug` | Megfelel / Pass | Near arm upright with near leg extended. The opposite arm extends back, and the back remains near floor. |
| 30 | `bird-dog` | Hibás / Defect | Both floor supports belong to the side nearer the camera, so the two extended limbs are ipsilateral. Use rear three-quarter view with left knee and right palm down, left arm forward and right leg back, and pelvis level. |
| 31 | `side-plank` | Bizonytalan / Uncertain | Front-oblique outline suggests slight hip drop, but camera and body contours obscure joint centerline. Show a straight shoulder–hip–ankle line with stacked feet and supporting elbow under shoulder from a clearer view. |
| 32 | `calf-raise` | Megfelel / Pass | Heels raised and forefeet on floor, with hands using stable support. |
| 33 | `db-step-up` | Megfelel / Pass | Two dumbbells and full working foot on a stable platform in setup. |
| 34 | `db-rdl` | Megfelel / Pass | Hip hinge with soft knees and dumbbells close to shins. |
| 35 | `db-bench-press` | Megfelel / Pass | Flat bench, planted feet and two dumbbells above chest. |
| 36 | `incline-db-press` | Megfelel / Pass | Two dumbbells in top press phase with incline back support and planted feet. |
| 37 | `db-reverse-fly` | Megfelel / Pass | Hinged torso, bilateral abduction and modest elbow flexion. |
| 38 | `face-pull` | Hibás / Defect | Lower strand disappears into the neck while both grips are at temple height, leaving a visibly broken rope path. Show each continuous split rope branch terminating in its own closed grip beside a temple. |
| 39 | `leg-extension` | Megfelel / Pass | Supported seated extension with the roller in front of both distal shins. |
| 40 | `cable-fly` | Megfelel / Pass | Two taut cable attachments, hands converged and elbows softly bent. |
| 41 | `incline-pushup` | Megfelel / Pass | Hands on raised stable surface and toes on floor in lower phase. |
| 42 | `modified-pushup` | Megfelel / Pass | Knees down, body supported from knees to shoulders, elbows track back. |
| 43 | `decline-pushup` | Megfelel / Pass | Feet on elevated surface and hands on floor in lower phase. |
| 44 | `pike-pushup` | Megfelel / Pass | Inverted-V hips with head lowered toward floor between hands. |
| 45 | `plyo-pushup` | Megfelel / Pass | Airborne hands and feet are consistent with a full-body plyometric push-up. Hands can be shown off floor with toes grounded if depicting the basic variant. |
| 46 | `archer-pushup` | Megfelel / Pass | Body shifted to bent support arm with opposite arm straight out laterally. |
| 47 | `prisoner-squat` | Megfelel / Pass | Hands behind head, chest up and feet planted in a squat. |
| 48 | `single-leg-squat` | Megfelel / Pass | Working foot flat, other leg raised and same stable support visible. |
| 49 | `squat-jump` | Megfelel / Pass | Both feet visibly airborne in a balanced squat jump. |
| 50 | `lunge-jump` | Megfelel / Pass | Split airborne legs in a plausible switch-jump phase. |
| 51 | `jumping-jacks` | Megfelel / Pass | Open stance and both hands up in a plausible jumping-jack phase. |
| 52 | `box-jump` | Megfelel / Pass | Both feet securely on top of a stable box with knees flexed after landing. |
| 53 | `db-front-squat` | Megfelel / Pass | Two dumbbells in shoulder-height rack in deep squat. |
| 54 | `single-arm-db-press` | Megfelel / Pass | One dumbbell pressed over chest on flat bench, pelvis level. |
| 55 | `single-arm-incline-press` | Megfelel / Pass | One dumbbell pressed over upper chest on incline bench, pelvis level. |
| 56 | `single-leg-press` | Megfelel / Pass | Only working foot contacts sled. Nonworking foot is clear of sled on fixed base. |
| 57 | `seated-leg-curl` | Megfelel / Pass | Both distal calves above roller, thighs restrained and back supported. |
| 58 | `single-leg-seated-curl` | Hibás / Defect | Working roller visibly attaches to an arm pivoting behind the hip under the seat. Show a true seated leg-curl lever pivot beside the working knee, with roller against distal calf and nonworking foot on the floor. |
| 59 | `leg-press-calf` | Megfelel / Pass | Forefeet contact platform at edge with heels free and knees softly bent. |
| 60 | `close-grip-bench` | Megfelel / Pass | Two hands about shoulder width, narrower than shown standard bench variant, with bar over torso. |
| 61 | `pullup` | Megfelel / Pass | Overhand grip, chin above bar and feet clear of floor. |
| 62 | `chinup` | Megfelel / Pass | Underhand grip with chin above bar and feet clear of floor. |
| 63 | `negative-pullup` | Megfelel / Pass | Start position above stable step with chin over bar and hands pronated. |
| 64 | `scapular-pullup` | Hibás / Defect | Shoe tips touch or nearly touch the floor, obscuring suspended load in a scapular pull-up. Raise the bar or bend knees, visibly clear both feet, and keep elbows straight with scapulae depressed. |
| 65 | `inverted-row` | Megfelel / Pass | Heels on floor and body held straight toward stable low bar. |
| 66 | `dip` | Megfelel / Pass | Feet clear of floor with two hands supporting on stable parallel bars. |
| 67 | `bench-dip` | Megfelel / Pass | Hands on stable bench and flexed knees with controlled bent-elbow dip position. |
| 68 | `diamond-pushup` | Hibás / Defect | Index fingers approach each other, but the thumbs do not meet and no diamond opening is visible. Show real thumb-to-thumb and index-to-index contact directly under the chest from oblique front view. |
| 69 | `pseudo-planche-pushup` | Megfelel / Pass | Hands well behind shoulder line and trunk braced, identifying a pseudo-planche lean. |
| 70 | `hanging-knee-raise` | Megfelel / Pass | Supported hang with knees flexed and drawn up. |
| 71 | `hanging-leg-raise` | Megfelel / Pass | Supported hang with legs mostly straight and raised. |
| 72 | `hollow-hold` | Megfelel / Pass | Lower trunk grounded, shoulders and straight legs raised in hollow shape. |
| 73 | `superman-hold` | Megfelel / Pass | Prone with modest arm and leg elevation. |
| 74 | `mountain-climber` | Megfelel / Pass | Push-up base with one knee driven forward beneath torso. |
| 75 | `band-row` | Megfelel / Pass | Taut low-anchored band, neutral torso and elbows drawn back. |
| 76 | `band-lat-pulldown` | Megfelel / Pass | Secure high attachment, both elbows pulled down and knees supported. |
| 77 | `band-chest-press` | Megfelel / Pass | Two resistance branches from behind, handles gripped in split stance. |
| 78 | `band-overhead-press` | Megfelel / Pass | Raised handles and a continuous band under both feet in plausible top phase. |
| 79 | `band-face-pull` | Bizonytalan / Uncertain | Lower band branch disappears at the far jawline and the far hand is wholly occluded. Show both hands by their respective temples and each uninterrupted branch from the anchor in a front three-quarter view. |
| 80 | `band-biceps-curl` | Megfelel / Pass | Band braced under both feet with supinated handles and elbows by torso. |
| 81 | `band-triceps-pushdown` | Megfelel / Pass | High band anchor with both hands down and elbows kept by sides. |
| 82 | `band-pallof-press` | Megfelel / Pass | Lateral taut band and clasped hands extended in front of stable torso. |
| 83 | `kb-goblet-squat` | Megfelel / Pass | Kettlebell by the handle horns at chest in deep squat. |
| 84 | `kb-deadlift` | Megfelel / Pass | Both hands on one bell between feet at plausible deadlift lockout. |
| 85 | `kb-swing` | Megfelel / Pass | Bell projected forward with hips extended and arms long in the float phase. |
| 86 | `kb-clean` | Megfelel / Pass | Kettlebell supported on outside forearm in rack. |
| 87 | `kb-press` | Megfelel / Pass | One kettlebell overhead with wrist stacked and the other arm relaxed. |
| 88 | `kb-row` | Megfelel / Pass | One kettlebell by working hip, support hand braced on thigh. |
| 89 | `kb-reverse-lunge` | Megfelel / Pass | Kettlebell held at chest, deeply bent front knee and rear knee hovering. |
| 90 | `kb-halo` | Hibás / Defect | Lower hand cups the kettlebell sphere without a visible secure grip, while only the top hand holds the handle. Show both hands gripping separate handle horns in a recognizable side-of-head halo phase. |
| 91 | `barbell-back-squat` | Megfelel / Pass | Bar supported by upper back with knees open and rack safety arms visible. |
| 92 | `conventional-deadlift` | Megfelel / Pass | Bar on floor close to shins and hands outside knees in a conventional stance. |
| 93 | `bench-press` | Bizonytalan / Uncertain | Shaft aligns with the rack J-cups at full reach, so the picture reads as setup. A shot of the shaft clearly forward of the cups over chest or in mid-press would prove the working pose, with safeties set below the bottom position. |
| 94 | `incline-bench-press` | Bizonytalan / Uncertain | Shaft aligns with rack J-cup height at arm extension. Show the shaft clear of the cups in a mid-rep position over upper chest and safeties below the bottom position. |
| 95 | `barbell-overhead-press` | Megfelel / Pass | Bar overhead with straight arms and upright torso. |
| 96 | `assisted-pullup-machine` | Megfelel / Pass | Both knees visibly supported on assisted machine pad with chin near bar. |
| 97 | `pec-deck` | Hibás / Defect | Both handheld center grips float in the athlete’s hands, while the actual machine arms remain open at the sides. Show two continuous pivot arms rotated inward with grips physically joined to them. |
| 98 | `cable-lateral-raise` | Megfelel / Pass | Plausible one-arm raise with taut cable to opposite-side low pulley. |
| 99 | `hack-squat` | Megfelel / Pass | Feet planted on footplate and shoulders, pelvis and back supported by sled. |
| 100 | `standing-calf-raise` | Bizonytalan / Uncertain | Both heels visibly rise, but stand platform extends under their apparent drop path. Show balls of feet on a narrow step with heels behind the edge and visibly free to descend. |
| 101 | `running` | Megfelel / Pass | Full-stride running posture with opposite arm drive. |
| 102 | `jogging` | Megfelel / Pass | Compact jogging stride with bent arms and running shoes. |
| 103 | `inline-skating` | Megfelel / Pass | Coherent inline wheel geometry and lateral skating push with support skate under torso. |
| 104 | `cycling` | Megfelel / Pass | Coherent bicycle, both hands on grips and feet on opposing pedals. |
| 105 | `walking` | Megfelel / Pass | One heel landing, the other toe departing and opposite arm swing. Leg overlap is consistent with the viewpoint. |
| 106 | `hiking` | Megfelel / Pass | Hiking boots, rocky incline, poles and pack mark uphill hiking posture. |
| 107 | `barbell-floor-press` | Hibás / Defect | At near full elbow extension the bar remains visibly below the rack J-cup openings, with no spotter. Use reachable low hooks/catches or visible spotter, head and shoulders on floor, and show a useful phase with upper arms grazing floor. |
| 108 | `barbell-curl` | Megfelel / Pass | Supinated bar grip, elbows near torso and upright posture. |
| 109 | `barbell-front-squat` | Megfelel / Pass | Bar visibly supported across front shoulders and elbows held forward in squat. |
| 110 | `barbell-hip-thrust` | Megfelel / Pass | Bar padding spans the hip crease with upper back braced on bench and feet planted. |
| 111 | `lying-barbell-triceps-extension` | Megfelel / Pass | Narrow-grip EZ bar with straight arms above upper torso in plausible extension finish. A flexed-elbow phase would better distinguish it from a press. |
| 112 | `sumo-deadlift` | Megfelel / Pass | Bar grounded between wide-set feet, hands inside knees and toes turned out. |
| 113 | `barbell-good-morning` | Megfelel / Pass | Bar on upper back, soft knees and hips back below rack hooks. |
| 114 | `single-arm-db-ohp` | Megfelel / Pass | Single dumbbell supported overhead with an upright torso. |
| 115 | `db-chest-fly` | Hibás / Defect | Both elbows are deeply bent in the open phase, visibly closer to a wide dumbbell press than the catalog fly. Keep a small fixed 15–25° bend, wrists neutral and dumbbells at chest level in a broad arc. |
| 116 | `chest-supported-db-row` | Megfelel / Pass | Chest on incline bench with feet stabilized and two dumbbells pulled back. |
| 117 | `concentration-curl` | Megfelel / Pass | Working upper arm braced against inner thigh with hand supinated. |
| 118 | `db-triceps-kickback` | Megfelel / Pass | Supported hip hinge and working elbow extended behind torso. |
| 119 | `walking-lunge` | Megfelel / Pass | Bottom forward-lunge posture with two dumbbells. Travel direction needs motion. |
| 120 | `single-leg-db-rdl` | Megfelel / Pass | Single-leg balance with slight supporting knee bend, free leg extends backward and one dumbbell hangs. |
| 121 | `single-leg-glute-bridge` | Megfelel / Pass | Planted heel and raised nonworking leg with shoulders on floor and hips elevated. |
| 122 | `reverse-crunch` | Megfelel / Pass | Pelvis curls upward and knees draw toward torso in reverse crunch. |
| 123 | `cable-pallof-press` | Megfelel / Pass | Side-on cable with handle at chest, valid Pallof start position. |
| 124 | `seated-calf-raise` | Megfelel / Pass | Thighs under pads, forefeet on step and heels behind edge in a plausible raise phase. |
| 125 | `arnold-press` | Megfelel / Pass | Dumbbells in front of chin with palms facing inward, the distinct Arnold start position. |
| 126 | `db-front-raise` | Megfelel / Pass | Both dumbbells raised at front about shoulder height with small elbow bend. |
| 127 | `db-shrug` | Megfelel / Pass | Shoulders elevated, straight arms and dumbbells at sides. |
| 128 | `preacher-curl` | Hibás / Defect | Elbow points alone perch on top portion of preacher pad, leaving almost all upper arms unsupported. Adjust seat/pad height so the backs of both upper arms rest broadly against the slopes and show a mid-curl. |
| 129 | `cross-body-hammer-curl` | Megfelel / Pass | Working dumbbell crosses torso in neutral grip while second hangs at side. |
| 130 | `t-bar-row` | Megfelel / Pass | Bar passes between legs to a clearly floor-mounted rear pivot, with hands controlling connected handle in front. |
| 131 | `pendlay-row` | Hibás / Defect | Both plates rest on floor, but the gripping segment sits visibly ahead of the feet, leaving a shoe-length reach from midfoot and clear lateral space in front of shins. Bring bar over midfoot and close to shins while retaining near-horizontal torso. |
| 132 | `stiff-leg-deadlift` | Megfelel / Pass | Legs visibly straighter than in RDL image and shaft close to shins in a hinge. |
| 133 | `hip-abduction-machine` | Megfelel / Pass | Pads contact lateral distal thighs/knees and feet are supported with thighs spread. |
| 134 | `hip-adduction-machine` | Bizonytalan / Uncertain | At finish pads run down the medial shins and feet appear on floor, obscuring distal thigh contact and mechanism tracking. Show both pads clearly against medial distal thighs and feet supported on moving arms. |
| 135 | `back-extension-45` | Megfelel / Pass | Thigh support below hip crease, ankles anchored and torso near leg line at extension. |
| 136 | `russian-twist` | Megfelel / Pass | Seated reclined position with opposite torso and lower-body orientations consistent with ribcage rotation. |
| 137 | `cable-crunch` | Megfelel / Pass | Taut rope to high pulley, knee support and visible upper-body flexion with hands beside head. |
| 138 | `farmer-carry` | Bizonytalan / Uncertain | Feet and shins overlap in a tightrope-like projection. Camera foreshortening makes true foot-track placement uncertain. Use wider three-quarter angle showing short parallel steps under separate hips. |
| 139 | `bear-crawl` | Hibás / Defect | Knees hover several inches above floor, and trailing leg reaches far back. Show a low hover only a few centimeters up at both knees, with a short opposite hand/foot step and back level. |
| 140 | `lateral-lunge` | Megfelel / Pass | Deep working-side hip and knee flexion with the opposite leg long and both feet down. |
