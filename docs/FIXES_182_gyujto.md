# FIXES 182 – gyűjtő

- A. Program- és gyakorlat-lenyitás animáció: a program-kártya és a gyakorlat-kártya egymás mellett is animált méretet használt (animateContentSize + AnimatedVisibility rugós alapbeállítással), ezért akadozott. Most egyetlen animáció van (TrainPilotAnimatedDisclosure: 220 ms tween + fade), a gazdakártya csak követi az elrendezést.
