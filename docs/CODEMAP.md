# Kódtérkép (funkció → fájl)

Belépés: [AGENTS.md](../AGENTS.md), közös munkarend: [AGENT_WORKFLOW.md](AGENT_WORKFLOW.md). A feladathoz csak a releváns szakaszt olvasd, utána a megnevezett fájlokat és teszteket. Ha hiányzik egy útvonal vagy szimbólum, célzott `rg --files` / `rg -n` kereséssel igazold a helyét; frissítsd a leképezést ugyanabban a PR-ban. Ne töltsd be a teljes repót. Nagy fájlban: `rg -n "fun Név" fájl` és célzott
sortartomány. Gyökerek: telefon `app/src/main/java/`, óra `wear/src/main/java/com/repforge/app/wear/`,
közös szerződések `shared/` (`com.repforge.shared`). Rövidítések: `ex/` = `com/example/`,
`rf/` = `com/repforge/app/`. Új funkció, fájl, áthelyezés, átnevezés vagy megváltozott tesztleképezés → frissítés ide. A szétszedés (docs/REFACTOR_PLAN.md) után a
nagy fájlok sorai frissülnek.

## Belépés, keret
| Funkció | Fájl |
|---|---|
| Indító Activity (manifest LAUNCHER) → `TrainPilotAppRoot` | `rf/MainActivity.kt` |
| App gyökér, fül/képernyő-váltás, lapok, health/settings VM bekötés | `ex/MainActivity.kt` (`TrainPilotAppRoot`) |
| Állapot (UI state), navigáció enumok | `ex/ui/viewmodel/TrainPilotUiState.kt`, `ex/model/TrainPilotModels.kt` |
| Fő ViewModel mag (állapotmezők, init, natív kötés/újratöltés, előzmény, perzisztencia, szünet) | `ex/ui/viewmodel/TrainPilotViewModel.kt` (1.4k) |
| VM kiterjesztések (R6a): navigáció/vissza; téma, nyelv, célok, gyors edzés lap; programok (könyvtár-mutáció, átnevezés, másolás, törlés, aktiválás); programszerkesztő (napok, gyakorlatok, sorrend, új program); naptár (törlés, újratervezés, esemény, visszavonás); gyakorlatkönyvtár + saját gyakorlat | `ex/ui/viewmodel/VmNavigation.kt`, `VmAppearance.kt`, `VmPrograms.kt`, `VmProgramEditor.kt`, `VmCalendar.kt`, `VmExerciseLibrary.kt` |
| VM aktív edzés (R6b): sorozat-szerkesztés/visszavonás; kezdő profil + ajánlott program; pihenő, intervall, összegző/gyakorlat-visszajelzés; edzésindítás (tervezett, coach, gyors, sor, kültéri/GPS); gyakorlatváltás/léptetés, kültéri metrika; befejezés + mentés | `ex/ui/viewmodel/VmActiveSets.kt`, `VmStarterProfile.kt`, `VmRestAndIntervals.kt`, `VmWorkoutStart.kt`, `VmExerciseSwitch.kt`, `VmFinishWorkout.kt` |
| VM napló/haladás/health/beállítások (R6c): naplókeresés, edzésrészlet, útvonal, PR; haladás/statisztika, izomterhelés, videó; health lap, testsúly, privát fotó, forrás, health-napló újratöltés; óra vezérlés/eszközinfó; backup, felhő-frissítés, platform/adatvédelmi hozzáférés, banner, natív beállítás; Studio módok + időzítő/hang/rezgés; entitás-leképezők (gyakorlat, program, PR, testsúly) | `ex/ui/viewmodel/VmLog.kt`, `VmProgress.kt`, `VmHealthWeight.kt`, `VmHealthJournal.kt`, `VmWatch.kt`, `VmBackupSettings.kt`, `VmStudioModes.kt`, `VmMappers.kt` |
| Felső fejléc, alsó nav, piros X | `ex/ui/components/common/TopHeaderAndNav.kt` |
| Fő navigáció helye (felül/alul), fejléc ✎ testreszabás | `ex/ui/components/common/NavBarPosition.kt` (`NavBarPosition`, `MainChrome`, `rememberMainChrome`, DataStore `nav_bar_position`), `TopHeaderAndNav.kt` (`MainNavRow`, `TrainPilotBottomTabBar`, ✎ gomb), `TrainPilotPageLayout.kt` (`PageLayoutRequest`, `customizablePage`), `SettingsMainScreen.kt` (`settings_nav_position`); teszt: `NavBarPositionTest.kt` |
| Kapszula fejlécgombok (lapos témák: 46 dp látható, 48 dp érintési cél), arany aktív jelölés | `ex/ui/components/common/HeaderCapsule.kt` (`FlatHeaderIconButton`, `HeaderCapsuleShape`, `activeCapsuleBrush`), `TopHeaderAndNav.kt` (`TopNavPillItem`); teszt: `NavBarPositionTest.kt` |
| App-szintű lágy sarok (26 dp: panelek, kártyák, ablakok, keretek; széles elemek kapszulává nőnek, <10 dp érintetlen) | `repforge/app/ui/theme/SoftShape.kt` (`SoftCorner`, `SoftShape`), `TrainPilotVisualSystem.kt` (`TrainPilotShapes`); az óra a sáv jobb oldalán: `ex/ui/components/StudioWorkoutHandoverBar.kt` |
| Téma és testreszabás egy kártyában (téma + fő nav helye) | `ex/ui/screens/settings/SettingsMainScreen.kt` (`settings_themes`, `settings_nav_position`) |
| Palettaválasztó lap, céldialógus | `ex/ui/components/common/PalettePickerSheet.kt`, `ex/ui/components/common/GoalsEditDialog.kt` |
| Gyakorlatvideó gomb, görgetés-segédek | `ex/ui/components/common/ExerciseVideoButton.kt`, `ex/ui/components/common/ScrollHelpers.kt` |
| Offline gyakorlatvideók (#468; saját AI-klip 640×640, régi Blender 784×576, a YouTube csak külső nyitás; az Részletek-állókép koppintásra a lejátszót nyitja: `ExerciseDetailMetadata.kt`) | `ex/ui/components/ExerciseMediaAssets.kt`, `ExerciseVideoResolver.kt`, `ExerciseVideoDialog.kt`, `inappvideo/OfflineExerciseVideoDialog.kt`, `inappvideo/OfflineExercisePlayback.kt` (`ExercisePlaybackSpeed`), `inappvideo/SecureExerciseVideoWebView.kt`, `inappvideo/YouTubePreviewVisibility.kt`, `app/src/main/assets/exercise-videos/`, `docs/design/468/manifest.json`; teszt `ExerciseMediaCoverageTest`, `InAppVideoPolicyTest`, emulátor `ExerciseVideoPreviewTest` |
| Alulról nyíló lapok, útvonalak | `ex/ui/components/TrainPilotSheetRoutes.kt`, `TrainPilotScreenSheet.kt`, `TrainPilotModalBottomSheet.kt` |
| Közös Liquid fülválasztó, kompakt piros X, rögzített gyorsedzés-viewport | `ex/ui/components/common/LiquidSegmentedTabs.kt`, `GlassSelectionPill.kt`, `TopHeaderAndNav.kt` (`TrainPilotRedCloseButton`), `ex/ui/components/QuickWorkoutHubSheet.kt`; valódi hosts regresszió: `DeviceSheetFeedbackRegressionTest.kt`, `FullHeightJournalEditorRegressionTest.kt` |
| Gombok, chipek, nyomásvisszajelzés, keretek | `ex/ui/components/TrainPilotControls.kt`, `rf/ui/theme/TrainPilotPressFeedback.kt`, `TrainPilotFrames.kt`, `TrainPilotButton.kt` |
| Témák/paletták, színek | `ex/ui/theme/TrainPilotPalettes.kt`, `Theme.kt`, `rf/ui/theme/NativeThemeTokens.kt` |
| Közös kijelölés és telt gomb feliratkontraszt (#349) | `ex/ui/theme/ThemeSelectionColors.kt`, teszt `app/src/test/java/com/example/ThemeSelection349Test.kt` |
| Saját téma (#350): modell, kontrasztfeloldás, hordozható JSON | `ex/ui/theme/CustomThemeDraft.kt`, `CustomThemeResolver.kt`, `CustomThemeCodec.kt` |
| Kyant Liquid Glass – jóváhagyott main-alapú K0–K5 integráció | `docs/KYANT_GLASS_PLAN.md`; K0: `gradle/libs.versions.toml`, `app/build.gradle.kts`, `rf/ui/journal/ExternalRoutePreview.kt`, `app/src/main/assets/third-party-licenses/kyant-backdrop-NOTICE.txt`, `.github/workflows/trainpilot-android-ci.yml` |
| Kyant központi anyagszerepek / ablakhoz kötött rétegek (K1) | `ex/ui/theme/KyantMaterialSpec.kt` (Panel, Tile, Navigation, Selection, Button, Input, Overlay; 0–100), `KyantGlass.kt` (public Backdrop API, scene/content guard), `GlassAwareScaffold.kt`, `TrainPilotGlassEngine.kt`, `GlassContentBackdrop.kt`, `ex/ui/components/TrainPilotModalBottomSheet.kt`; `app/src/test/java/com/example/KyantMaterialSpecTest.kt` |
| Ötödik Liquid Glass család (#350) | `ex/ui/theme/LiquidGlassPalettes.kt`, `TrainPilotGlassEngine.kt`, `GlassContentBackdrop.kt`, `GlassAwareScaffold.kt`, `ex/ui/components/common/LiquidGlassControl.kt`, `StudioPaletteCategories.kt`; terv és aktuális hatókör: `docs/LIQUID_GLASS_THEMES.md` |
| Liquid Glass optika/motor (#373): csúszka→paraméter leképezés, kapu, mozgásszabályok; AGSL forrás + egyszer fordított programok; lap/kártya anyag; élő tartalom-lencse; csúszó nav pill; nyomás-rugó | `ex/ui/theme/GlassOptics.kt`, `GlassShaders.kt`, `TrainPilotGlassEngine.kt`, `GlassContentBackdrop.kt`, `GlassMotionState.kt`, `ex/ui/components/common/GlassSelectionPill.kt`, `rf/ui/theme/TrainPilotPressFeedback.kt` (`glassPressMotion`); érintési lencse-buborék `ex/ui/theme/GlassTouchBubble.kt`; teszt `app/src/test/java/com/example/LiquidGlassOptics373Test.kt`, `LiquidGlassNav373Test.kt` |
| Liquid Glass élő háttér + saját háttérkép (2809/1): foltok, őr, órajel, gyökér-háttér, lap-háttér segédek; kép import/tár; csempe-festék (2809/3); keretkapu (2809/2) | `ex/ui/theme/GlassScene.kt`, `GlassShaders.kt` (`SCENE`, `SCENE_PHOTO`), `GlassAwareScaffold.kt` (`trainPilotPageBackdrop`, `trainPilotScreenBackdrop`), `rf/GlassBackdropImages.kt`, `ex/ui/components/common/LiquidGlassControl.kt` (választó), `ex/ui/theme/LiquidGlassPalettes.kt` (`glassTile`), `rf/ui/theme/TrainPilotFrames.kt` (`trainPilotFrame`, `trainPilotFrameStroke`, `liquidGlassDropsStroke`); teszt `LiquidGlass2809Test.kt`, `GlassBackdropStore2809Test.kt` |
| Liquid Glass iOS-szerű anyag (2810): fehéres tónus, háttér-fénysűrűség korlát és kontrasztmodell, kártya/csempe út, fejléc alatti fülek | `ex/ui/theme/GlassContrast.kt`, `GlassOptics.kt`, `GlassShaders.kt`, `LiquidGlassPalettes.kt` (`glassCardFill`, `glassTile`, `glassFallbackPaint`), `GlassAwareScaffold.kt` (`glassUnderlapRoute`); teszt `LiquidGlass2810Test.kt` |
| Saját téma lista / szerkesztő / előnézet / színvezérlők | `ex/ui/components/common/CustomThemeSection.kt`, `CustomThemeEditorSheet.kt`, `CustomThemePreview.kt`, `CustomThemeColorControls.kt`, `CustomThemeColorWheel.kt`; wireframe `docs/CUSTOM_THEME_EDITOR_350.md` |
| Saját téma tartós CRUD / alkalmazás / Wear színek / backup | `rf/data/store/TrainPilotSettingsStore.kt`, `rf/MainActivity.kt`, `rf/data/migration/LegacyWebViewMigrator.kt`, `wear/.../WearHomeTheme.kt` (`forWatch()`: sötét paletta → sötét óraalap; 2809: világos paletta → világos óraalap, a szöveg/vezérlő sötétedik; kontrasztőr 4,5:1 / 3:1, a tárolt paletta változatlan) |
| Saját téma teszt | `app/src/test/java/com/example/CustomTheme{Draft,Resolver,Store,Editor}350Test.kt`, `LiquidGlass350Test.kt`, `wear/src/test/java/com/repforge/app/wear/WearThemePersistenceRegressionTest.kt`, `Wear2808Test.kt` (óra kontraszt, pulzussor, lépés-frissesség, lünetta-ívek) |
| Szövegek (4 nyelv) | `ex/localization/TrainPilotStrings.kt`; képernyőkben `tr(lang, hu, en, de, ro)` (`ex/ui/screens/ScreenText.kt`) |

## Kezdőlap, gyors edzés
| Funkció | Fájl |
|---|---|
| Kezdőlap | `ex/ui/screens/HomeScreen.kt` |
| Mai állapot csempék és lenyíló lap | `ex/ui/screens/StudioTodayStatusGrid.kt`, `ex/ui/screens/health/HealthTodayStatusSheet.kt`, `ex/ui/screens/health/HealthTodayTileExtras.kt`, `ex/ui/screens/health/HealthTiles.kt` |
| Heti célok | `ex/ui/components/WeeklyGoals.kt`, `ex/ui/screens/health/HealthWeightAndGoals.kt` (`HealthWeeklyGoalsPanel`) |
| Gyors edzés lap | `ex/ui/components/QuickWorkoutHubSheet.kt`; a fejléc és a beágyazott választó regressziója: `Post2757PresentationRegressionTest.kt` |
| Coach tanács kártya | `ex/ui/components/HomeCoachAdviceCard.kt`, `rf/ui/coach/*` |

## Edzés fül, programok, naptár, könyvtár
| Funkció | Fájl |
|---|---|
| Edzés fül, módcsempék és Liquid következő nap | `ex/ui/screens/workout/WorkoutTabScreen.kt`, `ex/ui/screens/WorkoutTabDayCards.kt` |
| Aktiválás, függő szerkesztés, aktív azonosító mentése | `ex/ui/viewmodel/VmPrograms.kt`, `ex/ui/viewmodel/TrainPilotViewModel.kt` (persistProgramsToRoomAsync), `EditedProgramSaveRegressionTest.kt` |
| Programlista, programkártya, szerkesztő | `ex/ui/screens/workout/ProgramsListScreen.kt`, `ex/ui/screens/workout/ProgramCard.kt`, `ex/ui/screens/workout/ProgramEditorScreen.kt`; mentés `rf/StudioProgramSave.kt`, `rf/NativeProgramEditor.kt` |
| Naptár tervező és tartalomhoz igazodó Liquid hónaprács | `ex/ui/screens/workout/CalendarPlannerScreen.kt`, `ex/ui/screens/workout/PlannerControls.kt` (előnézet és vezérlők); logika `ex/model/StudioCalendarPlanning.kt`, `rf/ui/calendar/*` |
| Újratervezési előnézet és mentés közös számítása | `ex/model/StudioCalendarPlanning.kt`, `ex/ui/screens/workout/CalendarPlannerScreen.kt`, `ex/ui/viewmodel/VmCalendar.kt`; `StudioCalendarPlanningRegressionTest.kt` |
| Fotónapló teljes képernyős lapozója és privát képbetöltés | `rf/ui/progress/NativeProgressPhotoGallery.kt`; `LegacyRestoreEvidenceRegressionTest.kt` |
| Gyakorlatkönyvtár és Gyors edzés közös szűrősora, gyakorlatrészletek | `ex/ui/screens/workout/ExerciseLibraryScreen.kt`, `ExerciseMusclePicker.kt`, `ex/model/ExerciseMuscleRegion.kt`, `ex/ui/screens/workout/ExerciseDetailScreen.kt`, `ex/ui/screens/workout/AddCustomExerciseDialog.kt`; `trW` a `ex/ui/screens/workout/WorkoutScreenText.kt` |
| Gyakorlatlista nézetei és gombjai (lista/rács váltó, kapszula Indítás/Csere, rács-kártya, tartós nézetválasztás), kompakt alternatívák, edzéskártya [📱\|⌚] csempe és alsó Folytatás | `ex/ui/screens/workout/ExerciseLibraryRows.kt`, `WorkoutNotificationActions.kt`, `ExerciseStartCapsule.kt`, `ExerciseLibraryViewMode.kt`, `ExerciseAlternativesSection.kt`, `ex/ui/components/ExerciseThumb.kt` (`ExercisePoster`, `rememberExercisePoster`, 8 MiB), `StudioWorkoutHandoverBar.kt`, `ActiveWorkoutBottomBar.kt`; teszt `ExerciseLibraryViewModeTest`, `HandoverBannerOnceTest`; [FIXES](FIXES_gyakorlatlista.md) |
| Alternatív gyakorlatok csere módban és a gyakorlat részletein (összecsukható, katalógus-alapú ajánlás, szűrők), poszter-bélyegkép a listában, csere megerősítés | `ex/model/ExerciseAlternatives.kt`, `ex/ui/screens/workout/ExerciseAlternativesSection.kt`, `ex/ui/components/ExerciseThumb.kt`; lista és megerősítés: `ExerciseLibraryScreen.kt`; teszt `app/src/test/java/com/example/ExerciseAlternativesTest.kt` |
| „Az eszközeim": profil-felszerelés (hely + eszközök) szerkesztés, szűrő a könyvtárban és az alternatívák közt | `ex/model/MyEquipment.kt` (mentett profilcímkék, régi kulcsok), `rf/NativePlannerPolicy.kt` (állvány és pad), `rf/NativeProfileProgramPreview.kt`, `rf/NativeTrainingPrescription.kt`, `ex/ui/viewmodel/VmStarterProfile.kt`, `ex/ui/screens/workout/MyEquipmentSheet.kt`, `ex/ui/viewmodel/VmMyEquipment.kt` (mentés előtti adatcsere-ellenőrzés), `ex/ui/screens/settings/SettingsMainScreen.kt` (sor), `ex/ui/screens/workout/ExerciseMusclePicker.kt` (picker) |
| Izomtérkép, élő kijelölés, segédizmok, felszerelés | `ExerciseLibraryScreen.kt`, `ExerciseMusclePicker.kt`, `drawable-nodpi/exercise_anatomy_full.webp`, `drawable/exercise_region_calves.xml`, közös intenzitásmaszk: `ex/ui/components/visual/AnatomicalFigure.kt`; normál és Liquid regresszió: `app/src/test/java/com/example/ExerciseLibraryCompactRegressionTest.kt` |
| Személyes tervező (első profil) | `ex/ui/components/StudioPersonalPlannerDialog.kt`, `ex/ui/components/common/PersonalPlannerModal.kt` |

## Aktív edzés, mérés
| Funkció | Fájl |
|---|---|
| Erő / időzített / kétoldalas / kültéri GPS képernyő | `ex/ui/screens/measure/Active{Strength,Timed,Bilateral}WorkoutScreen.kt`, `ex/ui/screens/measure/ActiveOutdoorGpsScreen.kt`, közös: `ex/ui/screens/measure/MeasurementShared.kt` |
| Felső sáv, „Legutóbb” sor | `ex/ui/components/StudioActiveWorkoutTop.kt`, `StudioWorkoutHandoverBar.kt` |
| Pihenő dokk / kompakt pihenő | `ex/ui/components/StudioRestTimerDock.kt`, `StudioCompactRestControls.kt`, `rf/StudioRestTimer.kt`; görgetésfüggő nagy/kompakt (csak felhasználói görgetés): `ex/ui/components/RestDockScrollSizing.kt` |
| Sorozatkártya (oszlopfejléc egyszer: `StudioStrengthSetHeader`, egysoros sorok `setRowsSingleLine`) | `ex/ui/components/StudioStrengthSetCard.kt`, `ex/ui/screens/measure/ActiveStrengthWorkoutScreen.kt`; teszt `StudioStrengthSetCardRegressionTest` |
| Intervallum | `ex/ui/screens/measure/IntervalSettingsScreen.kt`, `rf/IntervalTimerService.kt` |
| Edzésidő és pihenő az Android értesítési sávban | `rf/IntervalTimerService.kt` (meglévő foreground szolgáltatás), `rf/WorkoutNotificationClock.kt` (állapot és natív időpontok), `rf/StudioWorkoutSessionPresentation.kt` |
| Átméretezhető Android-főképernyőwidget: edzésidő, pihenő, mentett paletta és Edzés megnyitása | `rf/WorkoutHomeWidget.kt`, `rf/WorkoutWidgetState.kt`, `rf/IntervalTimerService.kt`, `rf/MainActivity.kt`, `app/src/main/res/layout/workout_home_widget.xml`, `workout_home_widget_tall.xml`, `drawable/workout_widget_{icon,action}.xml`; teszt `app/src/test/java/com/example/WorkoutHomeWidgetTest.kt` |
| GPS műszerfal, útvonal és telefonos engedélykérés előtti tájékoztatás | `ex/ui/screens/OutdoorGpsDashboard.kt`, `ex/ui/screens/measure/ActiveOutdoorGpsScreen.kt`, `ex/ui/screens/workout/ActiveWorkoutScreen.kt`, `ui/workout/NativeGpsPermissionRecovery.kt`, `rf/DistanceTrackingService.kt`, `rf/GpsRouteStore.kt`, `PrivacyPolicyAndActivity.kt`, `app/src/main/res/values{,-en,-de,-ro}/native_gps_recovery.xml`; regressziók: `app/src/test/java/com/repforge/app/ui/workout/NativeGpsDisclosureRegressionTest.kt`, `app/src/test/java/com/example/ProgramExerciseQuickGpsAuditRegressionTest.kt`, `PlatformAccessRegressionTest.kt` |
| Edzésösszegzés és utólagos visszajelzés | `ex/ui/screens/measure/WorkoutSummaryScreen.kt`, `ex/ui/components/ExerciseFeedbackChips.kt`, `WorkoutFeedbackPopup.kt`; [jóváhagyott mockup](design/workout-summary-feedback/mockup.png) |
| Motor, időzítő-tulajdonos, mentés/lezárás | `rf/PhoneWorkoutEngine.kt`, `rf/PhoneWorkoutExecutionStore.kt`, `rf/TrainPilotWorkoutFinalization.kt`, `rf/ActiveWorkoutStore.kt` |

## Napló, fejlődés, statisztika
| Funkció | Fájl |
|---|---|
| Napló lista, edzés részletei, térkép | `ex/ui/screens/log/LogTabScreen.kt`, `ex/ui/screens/log/LogWorkoutDetailScreen.kt`, `ex/ui/screens/log/LogRouteMapScreen.kt` |
| Fejlődés, volumen, izomtérkép | `ex/ui/screens/progress/ProgressTabScreen.kt`, `ex/ui/screens/progress/ProgressVolumeAndMuscle.kt`, `ex/ui/screens/StudioVolumeChart.kt`. A Fejlődés, a naplózott edzés és a gyakorlatrészletek közös terhelési ábrája: `ex/ui/components/visual/MuscleHeatmapCard.kt`, `rf/ui/progress/NativeMuscleLoadVisual.kt`, `exercise_anatomy_full.webp`; regresszió: `StudioProgressUiRegressionTest` |
| Statisztikák, kardió | `ex/ui/screens/StudioStatisticsScreen.kt`, `rf/ui/progress/NativeCardio*` |
| PR rekordok | `ex/ui/screens/LoggedPrRecords.kt`, `rf/PersonalRecordCalculator226.kt` |
| Diagram koppintás/kijelölés | `ex/ui/components/TrainPilotChartSelection.kt` |
| Útvonaltérkép, gyakorlat-illusztráció, programtípus embléma, felszerelés-összegzés, óra/HC jelvény | `ex/ui/components/visual/` (`WorkoutRouteMapBox.kt`, `ExercisePostureIllustration.kt`, `ProgramTypeEmblem.kt`, `ProgramEquipmentSummary.kt`, `IntegrationBadges.kt`) |

## Egészség, súly, Coach
| Funkció | Fájl |
|---|---|
| Egészség fül (+ közös segédek `health/HealthScreenShared.kt`) | `ex/ui/screens/health/HealthTabScreen.kt` |
| Forrásválasztás, szinkron részletei, intervallum chipek | `ex/ui/screens/health/HealthSourcesContent.kt` |
| Testsúlynapló, fotó | `ex/ui/screens/health/HealthWeightAndGoals.kt` (`WeightLogBody`), `rf/ui/progress/NativeWeightJournalRepository.kt`, `rf/NativeWeightPhotos.kt` |
| Health VM, előtéri frissítés, kapu | `rf/ui/health/HealthDashboardViewModel.kt`, `NativeHealthAutoRefreshGate.kt`, `NativeHealthAppRefreshPolicy.kt` |
| Szinkron ütemezés (előtér/háttér percek, Google auto) | `rf/NativeSyncSchedule.kt` |
| HC háttér job, BLE óra szolgáltatás | `rf/HealthBackgroundServices.kt` |
| Health Connect / Samsung olvasás, napló tár | `rf/HealthConnectRepository.kt`, `rf/SamsungHealthRepository.kt`, `rf/NativeHealthSync.kt` · napló tár: `rf/HealthJournalStore.kt` (séma, meta, tranzakció, beállítás, sync-állapot), `rf/HealthJournalIngest.kt` (rekord/nap írás), `rf/HealthJournalQueries.kt` (projection, page, forrásnap), `rf/HealthJournalBackup.kt` (export, restore, erase) |
| Külső edzés #359 (HC session modell, Samsung jelöltek, Room import, kézi + opt-in előtéri automatikus import, saját forrású metrikák) | `rf/ExternalWorkout.kt`, `rf/ExternalWorkoutImport.kt`, `rf/ExternalWorkoutAutoImport.kt`, `rf/ExternalWorkoutMetrics.kt`, `rf/ExternalSessionEvidence.kt`, `rf/ExternalWorkoutSourceDeletion.kt`, `rf/ExternalWorkoutAssociation.kt`, `rf/ui/progress/ExternalProgressSummary.kt`, `rf/ui/journal/JournalExternalWorkoutMetrics.kt`, `rf/ui/journal/ExternalHeartRateZones.kt`, `rf/ui/journal/ExternalRoutePreview.kt`, `rf/ExternalRouteStore.kt`, `rf/HealthConnectJournal.kt`, `rf/HealthConnectLegacyBridge.kt`, `rf/HealthConnectRepository.kt`, `rf/SamsungSdkReader.java` |
| Importált edzés neve (#359, `userTitle359` a forrás-pillanatképen kívül, szinkron nem írja felül) és forrás csak a Forrás fülön | `rf/NativeJournalEditor.kt` (`USER_TITLE`, `savedTitle`), `rf/ui/journal/JournalEditorDialog.kt` (`journal_editor_title`), `ex/model/TrainPilotModels.kt` (`externalUserTitle`, `externalSourceLabel`), `ex/ui/screens/log/LogWorkoutDetailScreen.kt`, `LogTabScreen.kt`; teszt `app/src/test/java/com/repforge/app/ExternalWorkoutName359Test.kt` |
| Alvásösszesítő telefon + óra (#367/9): közös unió, telefon Today-csempe értéke a home snapshotban, órán éjszakai szakaszok összege | `shared/.../SleepNightTotal.kt`, `rf/NativeDailyHealthDetails.kt` (`sleepMinutes`), `rf/WatchSleepSummary367.kt`, `rf/WearSyncRepository.kt` (`sleepSummary367`), `wear/.../WatchHomeStore.kt`, `wear/.../WearDailyHealth.kt` (`wearSleepDisplay` friss `computedAt` ≤`WEAR_PHONE_SLEEP_FRESH_MS`, `wearSleepSpansAfter`); teszt `SleepNightTotalTest`, `WatchSleepSummary367Test`, `WearDailyHealthTest` |
| Külső edzés import panel, automatikus import kapcsoló, négy nyelv | `ex/ui/screens/health/ExternalWorkoutImportPanel.kt` (meglévő szinkronból tárolt jelöltek) |
| Kalória/energia | `rf/HealthProjectionsAndEnergy.kt` |
| Coach képernyő, készenlét | `ex/ui/screens/health/CoachDetailScreen.kt`, `rf/ui/coach/NativeCoachReadiness.kt` |

## Beállítások, felhő, mentés
| Funkció | Fájl |
|---|---|
| Beállítások főoldal | `ex/ui/screens/settings/SettingsMainScreen.kt` |
| Óra és szinkron oldal | `ex/ui/screens/settings/WatchAndSyncScreen.kt` |
| Google Cloud kártya (állapot, auto, „Szinkron most”, leválasztás lap) | `ex/ui/screens/settings/GoogleCloudSyncCard.kt` (`GoogleDisconnectSheet`) |
| Google szinkron motor, Drive-összefésülés | `rf/GoogleSyncRepository.kt` (auth, Drive/Naptár szinkron, karbantartás), `rf/GoogleSyncMerge18.kt` (#18 összefésülő motor `*18`), `rf/GoogleSyncTransport.kt` (HTTP, Drive-fájl/fotó, naptár, hibaüzenet), `rf/GoogleAutoSyncWorker.kt`, `rf/ui/settings/SettingsViewModel.kt`, `rf/ui/settings/NativeGoogleMaintenance*.kt` |
| Mentés / visszaállítás | `ex/ui/screens/settings/BackupRestoreScreen.kt`, `rf/BackupRestoreManager.kt`, `rf/BackupJsonIO.kt`, `rf/BackupFileName.kt` (javasolt fájlnév: dátum+idő, `BackupFileNameTest`) |
| Engedélyek, privát fotók | `ex/ui/screens/settings/PermissionsScreen.kt`, `rf/NativePrivacyControls.kt` |
| Adatbázis, migráció, DataStore | `rf/data/db/*`, `rf/data/migration/*`, `rf/data/store/TrainPilotSettingsStore.kt` |

## Telefon ↔ óra
| Funkció | Fájl |
|---|---|
| #351 automatikus órás mérés: telefonos indítási kérés, élő mérési ACK, előtéri fallback | `ex/ui/viewmodel/VmWatchMeasurement.kt`, `ex/ui/components/StudioWorkoutHandoverBar.kt`, `rf/WearSyncStoresAndHandoff.kt`, `wear/.../WearHealthService.kt`, `WearBackgroundMeasurement.kt`, `WearBackgroundSensorAccess.kt`, shared `WearMeasurementRequest351.kt` |
| #510 mérés folytatása, aktív jelzés vs. adat, átadás-diagnosztika | `rf/PhoneMeasurementReconnect351.kt` (`indicator`, `liveData`, `confirmsRunningRequest`), `ex/ui/components/StudioWorkoutHandoverBar.kt`, `ex/ui/viewmodel/VmWatchMeasurement.kt`, `rf/WatchHandover510.kt`, `ex/ui/viewmodel/VmWatch.kt`; Wear `WearDiagnostics510.kt` (`wearActiveRecordingAction`, logcat `TrainPilot510`), `WearBackgroundMeasurement.kt`, `WearHealthService.kt` (`liveRecording`); teszt `app/.../WatchMeasurementResume510Test.kt`, `wear/.../WearMeasurementResume510Test.kt`; beragadt telefonos tükör cseréje (`WearPhoneClosure2809.mirrorStartedBefore510`, `WorkoutSnapshotStore` `startedLater510`), kidobás szűkítése (`WearPhoneClosure2809.incomingProvablyOlder510`, `snapshotRefused olderWorkout`, `WearDiagnostics510.snapshotInstalled`) teszt `wear/.../WearStuckMirror510Test.kt`; élő nyugta első pulzusmintája a 5 mp-es fojtás nélkül (`WearLivePublishGate.kt`: `wearLivePublishDue`, `WearLivePublishGate`, a `WearHealthService.persist` használja) teszt `wear/.../WearLivePublishGateTest.kt`; kikapcsolt kijelzős indítás korlátos CPU-ébrentartása (FIXES 184/A: `WearStartWakeHold.kt`: `WearStartWakeHold`, `WearMeasurementStartWake`, `WEAR_START_WAKE_MAX_MS`; tartás `WearBackgroundMeasurement.receive` és `WearHealthService.onStartCommand`, elengedés első új minta `persist`, `finish`/`fail`/`end`/`onDestroy`, nem induló `drain`-kimenetek) teszt `wear/.../WearStartWakeHoldTest.kt` |
| Átadás utáni folytatás és banner: Folytatás a felső kártyában (`workoutNeedsPhoneResume`, `resumeActiveWorkoutInPlace`), banner egyszer, színosztály `workoutBannerIsError` | `ex/ui/components/StudioWorkoutHandoverBar.kt`, `ex/ui/viewmodel/VmNavigation.kt`, `VmWatch.kt` (`HANDOVER_ACK_MESSAGE`); teszt `HandoverBannerOnceTest.kt`, `HandoverResumeRegressionTest.kt`; napló `docs/FIXES_handover_resume.md` |
| Futó edzés: csere, eltávolítás, rögzített sorozatok megtartása a naplóhoz | `ex/ui/viewmodel/VmExerciseSwitch.kt`, `ex/ui/screens/workout/ExerciseLibraryScreen.kt`, `rf/StudioWorkoutBridge.kt`, `rf/TrainPilotWorkoutFinalization.kt`, shared `WorkoutExerciseQueue.kt`, `wear/.../WorkoutSnapshotStore.kt` |
| Stopperes sorozat hozzáadása, javítása, megerősített törlése | `ex/ui/screens/measure/TimedWorkoutSetsPanel.kt`, `ActiveTimedWorkoutScreen.kt`, `ActiveBilateralWorkoutScreen.kt`, `rf/NativeWorkoutEditing.kt`, `PhoneWorkoutExecutionStore.kt`; regresszió: `StudioLiveStopwatchRegressionTest` |
| Telefon oldali szinkron, távoli mérésindítás | `rf/WearSyncRepository.kt`, `rf/WearSyncStoresAndHandoff.kt`, `rf/WearCommandListenerService.kt` |
| Közös szerződések (ownership/epoch/ACK, GPS csomag) | `shared/.../com/repforge/shared/*` |
| Készülékes edzésátadás, mérés és Google-engedélyezés | `ex/ui/viewmodel/VmWatch.kt`, `VmWatchMeasurement.kt`, `rf/WearSyncRepository.kt`, `rf/WearSyncStoresAndHandoff.kt`, Wear `WearWorkoutHandoff.kt`, `WearOwnership193.kt`, `WearHomeDashboardState.kt`, `rf/NativeGoogleAuthorizationPolicy.kt`, `rf/GoogleSyncRepository.kt`. Tesztek `WatchMeasurementStart351Test.kt`, `WearWorkoutHandoffTest.kt`, `WearHomeDashboardStateTest.kt`, `NativeGoogleAuthorizationRegressionTest.kt`. |
| Óra átvétel/átadás gombok (kezdőlap, vezérlő-overlay, „Átvétel kérése…”) – csak meglévő belépési pont | `wear/.../WearHandover.kt` (`wearHandoverAction` timerOwner/handoff193 → TAKE_OVER/GIVE_TO_PHONE/PENDING_*, `wearHandoverDispatch` → `onRequestOwnership193` = `WearOwnership193.request` ill. `openOnPhone`, `wearHandoverExitRoute`), `ui/WearHandoverUi.kt` (`WearHandoverPill` 40 dp/12 dp sarok, `WearHandoverPendingScreen`), `WearHomeDashboard.kt` (`wear-handover-actions`), `ui/WearWorkoutControlOverlay.kt` (Telefonra/Vége sor), `ui/WearAppRoot.kt` (útvonal `handover193`), szöveg `WearOwnershipText193.kt`; átvétel utáni egyszeri folytatás `wearHandoverResumeToken`/`wearHandoverAutoResume`; telefonos órán-tulajdonú vezérlés: `ex/ui/components/ActiveWorkoutLiveBar.kt`, `ActiveWorkoutBottomBar.kt` (`workoutNeedsPhoneTakeBack` → „Edzés visszavétele” = `toggleWatchControlMode`); teszt `wear/.../WearHandoverButtonsTest.kt`, `app/.../WatchOwnedPhoneControlsTest.kt`; napló `docs/FIXES_watch_handover_buttons.md` |
| Óra vizuális előnézet (debug-only, CI képernyőképek; kiadásba nem kerül) | `wear/src/debug/.../WearVisualPreviewActivity.kt` (valódi `TrainPilotWearApp`, állapotonként friss indítás Intent extrával, fókuszkapu), `WearVisualPreviewFixtures.kt` (`WEAR_VISUAL_PREVIEW_STATES`, memóriabeli fixture + `WearVisualPreviewContext`: memóriás prefs, tiltott service bind/start), `wear/src/androidTest/.../WearVisualPreviewTest.kt` (emulátor), `wear/src/testDebug/.../WearVisualPreviewJvmTest.kt` (Robolectric tartalék), `scripts/run_wear_visual_preview.sh`, `.github/workflows/trainpilot-wear-visual-preview.yml`; leírás és „Telefon”/pulzuskésés elemzés `docs/WEAR_VISUAL_PREVIEW.md` |
| Napi pulzus részlet a kiválasztott napra (Egészség, „Utolsó 7 nap”) | `app/src/main/java/com/example/ui/screens/health/HealthTodayTileExtras.kt` (`PulseDayDetail`), `WeeklyDayBars(onSelected)` a `WeeklyGoals.kt`-ban; teszt `PulseDayDetailRegressionTest.kt` |
| Telefon vizuális előnézet (debug-only JVM képernyőképek, DEMO adat) | `app/src/testDebug/java/com/example/PhoneVisualPreviewJvmTest.kt` (kezdőlap, élő sáv óra/telefon vezérléssel, súlyzós edzés, gyakorlat-részletek állóképpel), képernyőkatalógus nyelv × betűméret × téma és jelzők (`PhoneScreenCatalogJvmTest.kt`), `.github/workflows/trainpilot-phone-visual-preview.yml`; leírás `docs/WEAR_VISUAL_PREVIEW.md` |
| Óra edzésképernyő Átvétel/Átadás gomb, overlay középső hely, pulzus „Mérés indul…/nincs jel” (mockup 4) | `wear/.../WearWorkoutHandoverHr.kt` (`wearHandoverChipTone`, `wearHandoverChipFits`, `wearOverlayMiddle`, `wearPulseLine`, `WearPulseWaitClock`, `wearAvailabilityAfterOwnershipCheck`), `ui/WearWorkoutHandoverChip.kt` (`LocalWorkoutHandover`, chip a `SetHeading` alatt), `ui/WearWorkoutControlOverlay.kt`, `ui/WearWorkoutMenuAndSummary.kt`, `ui/WearWorkoutFooterUi367.kt` (`WearPinnedPulse`), `WearHealthService.kt`; teszt `wear/.../WearWorkoutHandoverHrTest.kt`; napló `docs/FIXES_watch_workout_handover_hr.md` |
| Óra UI (menü, napló, naptár, egészség, edzés, összegzés) | `wear/.../ui/`: `WearAppRoot.kt` (gyökér, navigáció), `WearMenuScreens.kt`, `WearJournalScreens.kt`, `WearCalendarScreens.kt`, `WearHealthScreen.kt`, `WearWorkoutScreens.kt`, `WearWorkoutControlOverlay.kt` (ideiglenes vezérlők és peremvédett edzésgesztus), `WearWorkoutV2.kt` (sorozatérték, korábbi teljesítmény, pihenő), `WearTimedSetScreens.kt`, `WearValueControls.kt`, `WearWorkoutMenuAndSummary.kt`, `WearFinishPreview.kt` (mentés előtti összegzés, meglévő lezárási pillanatkép), `WearControlTargets367.kt` (célazonosított UI-callbackok), `wear/.../WearWatchControls367.kt` (óratulajdonú pihenő/pause tartós parancs), `app/.../NativeWatchControlAdmission367.kt`, `NativeTransferredRestAdmission367.kt` (telefonos validáció és ACK), `WearPhoneControls367.kt`, `PhoneRemotePause367.kt`, `PhoneRemoteRest367.kt` (natív telefon-tulajdonú távoli vezérlés), `shared/.../IntervalTimeline193.kt` (fázisonkénti opcionális pihenőfelülírás, átadható checkpoint), `WearUiPrimitives.kt`/`WearUiTokens.kt`; `WearMainNavigation.kt` (főlapok, szélső visszagesztus megőrzése), `WearDailyHealthScreen.kt` (napi helyi adatok, engedély), `WearDailyPulse.kt` (előtéri passzív pulzus + napi összeg callback), `wear/.../WearDailyHealth.kt` (független passzív mérési cache, `WearDailyHealthRestoreReceiver` újraindítás/frissítés utáni feliratkozás), `wear/.../WearHomeDashboard.kt` + `WearHomeDashboardState.kt` (stabil pulzussor `wearHomePulse`, lünetta-ívek `wearHomeArcLayout`), `WearMenu216.kt` |
| Óra edzésképernyő #367 2. fázis (3.1–3.8): egy elsődleges alsó gomb minden képernyőtípuson (állapotgép), rögzített pulzussor a gomb felett, stabil stopper-arc, vezérlő-overlay felirattal, érintészár 3 mp, lapozási küszöbök | `wear/.../WearWorkoutFooter367.kt` (`wearFooterState`, `wearWorkoutPulse`, `wearLiveMovementRow`, `wearShowPreviousRow`, stopper-konstansok), `ui/WearWorkoutFooterUi367.kt` (`WearPrimaryFooter`, `WearPinnedPulse`, `WearTimerFace`), `WearActionLayout.kt` (`wearWorkoutPageLayout`), `ui/WearUiPrimitives.kt` (`FixedRoundPanel` pinned/footerSize), `ui/WearWorkoutScreens.kt` (`WorkoutPanel`, `WearWorkoutFooter`, `WearQuickUndo`), `ui/WearTimedSetScreens.kt`, `ui/WearWorkoutControlOverlay.kt`, `WearPageSwipe367.kt` (`wearSwipeMayStart`, `wearSwipeCommits`, `wearSwipePageDirection`, küszöbök), `ui/WearMainNavigation.kt`, `WearTouchLock189.kt` + `WearTouchLockedScreen189.kt` (`wearUnlockHoldInside`, `wearUnlockSecondsLeft`); teszt `wear/src/test/.../Wear367Phase2Test.kt` |
| Óra adatfogadás, tulajdon, GPS-útvonal és lokalizált tájékoztatás | `wear/.../WearDataListenerService.kt`, `WearOwnership193.kt`, `WearGps193.kt`, `WearGpsRouteService193.kt`, `WearGpsText193.kt`, `WearMenu216.kt`, `wear/.../ui/WearMenuScreens.kt`; location-permission regresszió: `wear/src/test/java/com/repforge/app/wear/WearRecordingStateTest.kt` |
| 2809 fantom edzés ellen: telefonos lezárás tombstone, elakadt telefonos tükör elejtése, explicit telefonos elvetés (marker + órás ACK), újraindítás utáni automatikus mérés kapuja; telefonon reconnect csak terminális vetület / élesített mérés | `wear/.../WearPhoneClosure2809.kt`, `WorkoutSnapshotStore.kt` (`save`), `rf/PhoneMeasurementReconnect351.kt`, `rf/WearCommandListenerService.kt`, `rf/TrainPilotWorkoutFinalization.kt` (`discardWorkout`), `rf/ActiveWorkoutStore.kt` (`clear`), shared `WorkoutOwnership193.PHONE_DISCARD_2809`; teszt `wear/.../Wear2809PhantomWorkoutTest.kt`, `app/.../WatchPhantomWorkout2809RegressionTest.kt` |

## Teszt, CI, kiadás
| Funkció | Fájl |
|---|---|
| Gyűjtő regressziós tesztek | `app/src/test/java/com/example/Collector*RegressionTest.kt` |
| Fájlméret-őr, áthelyezés-ellenőrzés | `app/src/test/java/com/example/SourceSizeGuardTest.kt`, `scripts/verify_move.py` |
| Opcionális Android-emulátoros vizuális előnézet (#477) | `.github/workflows/trainpilot-visual-preview.yml`, `scripts/run_visual_preview.sh`, `app/src/debug/AndroidManifest.xml`, `app/src/debug/java/com/repforge/app/VisualPreviewActivity.kt`, `app/src/androidTest/java/com/repforge/app/VisualPreviewTest.kt`; [leírás](VISUAL_PREVIEW.md) |
| CI, aláírt kiadás, Play | `.github/workflows/trainpilot-android-ci.yml`, `trainpilot-persistent-signing.yml`, `trainpilot-play-internal-aab.yml` |
| Verzió | `app/build.gradle.kts`, `wear/build.gradle.kts` |
| Play áruházi adatlap és helyengedély-nyilatkozati forrás | `docs/PLAY_LISTING.md`, `docs/PLAY_HEALTH_DECLARATIONS_2026-11-13.md` |

Megjegyzés: a `rf/ui/{home,journal,calendar,programs,workout,settings}/` alatti `*Screen.kt` fájlok egy része
régi natív képernyő; mielőtt módosítod, `rg` -vel nézd meg, hívja-e valami (az élő UI a `com.example` fa).

| Kyant K2 közös vezérlők és integráció | `ex/ui/theme/GlassSurfaces.kt` (state tint), `LiquidGlassPalettes.kt` (glassControlPaint), `TrainPilotGlassEngine.kt` (cheap Button/Input/Performance), `rf/ui/theme/TrainPilotButton.kt` (audited primary action), `ex/ui/components/TrainPilotControls.kt`, `GlassContentBackdrop.kt` (nested header controls), `KyantK2IntegrationTest.kt` |

| K2 overlay and switches | `ex/ui/components/TrainPilotControls.kt` (`TrainPilotSwitch`), `TrainPilotAlertDialog.kt` (own-window glass overlay), `TrainPilotModalBottomSheet.kt` (default handle), `ex/ui/screens/StudioWorkoutModesDialog.kt`, `ex/ui/screens/settings/SettingsMainScreen.kt` |

| Kyant dialog window isolation | `ex/ui/theme/KyantWindowOverlay.kt` (Android-only backdrop types behind glass/API/optics gate; common alert dialog remains JVM-compatible candidate) |

| K2 popup and sheet finish | `ex/ui/components/TrainPilotDropdownMenu.kt`, `ex/ui/theme/GlassSurfaces.kt` (`glassOverlayFill`), `KyantWindowOverlay.kt` (közös Overlay-lencse, 2812/2), `GlassSurfaces.kt` (`sheetUsesGlass`, `LocalGlassOverlay`, ablakon belüli szerepfesték/perem), `app/src/test/java/com/example/LiquidGlassOverlay2812Test.kt`, `TrainPilotModalBottomSheet.kt`, status banner in `ex/MainActivity.kt` |

| K3 scene paint cache | `ex/ui/theme/GlassScenePaintCache.kt` (bounded last-value slots), `GlassScene.kt` (host-owned cache), `KyantK3CacheTest.kt` (reuse/invalidation) |

| K3 single root scene | `ex/ui/theme/KyantGlass.kt` (`KyantSceneBackground`, reuse same captured layer), `GlassAwareScaffold.kt` (empty sibling before scaffold), `KyantK3CacheTest.kt` (source contract) |

| K3 battery saver | `ex/ui/theme/GlassPowerSave.kt` (host-only power mode observer), `GlassScene.kt` (static drift gate), `KyantK3CacheTest.kt` (mode matrix) |

| 2813 görgethető tartalom és mért fix glass sávok | `ex/ui/theme/GlassScrollChrome.kt`, `MeasuredScrollChrome.kt`, `GlassAwareScaffold.kt`, `GlassContentBackdrop.kt` (külön chrome gate, list capture, in-scroll top/bottom padding); teszt `GlassScrollChrome2813Test.kt` |

| 2814 edzés-prompt és értékmenü | `ex/ui/components/WorkoutFeedbackPopup.kt`, `WorkoutEditorAppearance.kt`, `StudioActiveWorkoutPresentation.kt`, `TrainPilotAlertDialog.kt`, `TrainPilotDropdownMenu.kt`, `StudioStrengthSetCard.kt`; teszt `WorkoutEditorAppearance2814Test.kt` |

| Liquid Drop 2814 (L1–L6) | `ex/ui/theme/LiquidDropMaterial.kt` (policy, bounded paint, same-window lens), `KyantMaterialSpec.kt`, `KyantGlass.kt`, `TrainPilotGlassEngine.kt` (cached bevel); common `TrainPilotControls.kt`, `rf/ui/theme/TrainPilot{Button,OutlinedButton,ActionButtons}.kt`; teszt `LiquidDrop2814Test.kt` |

| 2814/4 edzés-egészségadat audit | `docs/WORKOUT_HEALTH_2814.md`; `rf/NativeLiveWorkoutHealth.kt`, `StudioWorkoutSummaryPresentation.kt`, `NativeWorkoutHealth.kt`, `NativeWorkoutActiveWindows.kt`, `NativeWorkoutHealthSummary.kt`, `SamsungSdkReader.java`, `SamsungHealthRepository.kt`; teszt `WorkoutHealth2814ContractTest.kt` |

| 2814 H2 automatikus edzés-egészség visszaolvasás | `rf/WorkoutHealthAutoReconcile.kt`, `rf/NativeWorkoutHealth.kt`, `rf/ui/health/HealthDashboardViewModel.kt`, `rf/data/db/TrainPilotDaos.kt`; teszt `WorkoutHealthAuto2814Test.kt` |

| 2814 H1/H3 élő preview és külön energia | `ex/ui/components/StudioWorkoutHealthPreviews.kt`, `StudioLiveWorkoutHealth.kt`, `rf/NativeLiveWorkoutHealth.kt`, `NativeWorkoutHealthSummary.kt`, `StudioWorkoutSummaryPresentation.kt`, `rf/ui/journal/JournalWorkoutHealthSummary.kt`; teszt `WorkoutLiveHealth2814Test.kt` |

| 2814 egészségnapló mentett edzésenergia | `rf/ui/health/HealthWorkoutEnergyDay.kt`, `HealthRecordDayDetails.kt`, `rf/data/db/TrainPilotDaos.kt`, `ex/ui/components/StudioHealthRootEffects.kt` |

| Samsung órás energia 2814 | `rf/SamsungSdkReader.java`, `SamsungHealthRepository.kt`, `rf/ui/health/SamsungHourlyEnergy.kt`, `HealthRecordDayDetails.kt`, `ex/ui/components/StudioHealthMetricsBrowser.kt`; teszt `SamsungHourlyEnergy2814Test.kt` |

| 2815 kalória coverage és naplóparitás | `rf/WorkoutEnergyCoverage.kt`, `HealthConnectRepository.kt`, `HealthConnectLegacyBridge.kt`, `NativeWorkoutHealthSummary.kt`, `WorkoutHealthAutoReconcile.kt`, `rf/ui/health/HealthWorkoutEnergyDay.kt`, `rf/ui/journal/JournalWorkoutHealthSummary.kt`, `ex/ui/screens/health/HealthTodayTileExtras.kt`, `ex/ui/components/StudioHealthMetricsBrowser.kt`; teszt `WorkoutEnergyCoverage2815Test.kt` |

| 2815 Wear energia receipt és naplóparitás | `rf/WearWorkoutEnergyEvidence.kt`, `TrainPilotWorkoutFinalization.kt`, `WearSyncRepository.kt`, `NativeWorkoutHealthSummary.kt`, `StudioWorkoutSummaryPresentation.kt`, `ex/ui/screens/measure/WorkoutSummaryScreen.kt`, `rf/ui/health/HealthWorkoutEnergyDay.kt`; teszt `WearWorkoutEnergy2815Test.kt`, `JournalWorkoutHealthRegressionTest.kt`, `NativeHealthJournalRegressionTest.kt` |

| #403 első szakasz: Health Connect az első, pulzus időbélyeges mintákból és késői csatolás | `rf/NativeWorkoutHeartRate.kt`, `HealthConnectRepository.kt`, `HealthConnectLegacyBridge.kt`, `NativeWorkoutHealth.kt`, `NativeWorkoutHealthSummary.kt`, `WorkoutHealthAutoReconcile.kt`; teszt `WorkoutHeartRate403Test.kt`, `JournalWorkoutHealthRegressionTest.kt`, `WorkoutHealthSummaryRegressionTest.kt` |

| #403 telefonos kiegészítők és adatprioritás | `rf/NativePrivacyControls.kt`, `rf/NativeHealthProviderBatch.kt`, `rf/PhoneMeasurementReconnect351.kt`, `rf/ui/coach/NativeSelectedCoachReadings.kt`, `ex/ui/viewmodel/VmHealthJournal.kt`, `ex/ui/components/StudioPlatformAccess.kt`, `StudioWorkoutHandoverBar.kt`, `ex/ui/screens/settings/WatchAndSyncScreen.kt`, `ex/ui/screens/health/HealthSourcesContent.kt` |
| Közös edzés közbeni és lezárási gyakorlat-visszajelzés | `ex/ui/components/StudioActiveWorkoutPresentation.kt`, `WorkoutFeedbackPopup.kt`, `FeedbackLevelStrip.kt` (térerő-sávos szintválasztó + összecsukott `FeedbackSummaryHeader`); teszt `StudioActiveFeedbackRegressionTest.kt` |
| #405 Liquid Glass | `ex/ui/theme/GlassTouchBubble.kt` (érintésfény), `KyantGlass.kt` és `LiquidDropMaterial.kt` (egyetlen optikai felület), `ex/ui/components/TrainPilotModalBottomSheet.kt` és `ex/ui/screens/health/HealthTodayStatusSheet.kt` (Mai állapot fagyasztott háttér), `ProgressVolumeAndMuscle.kt`, `rf/ui/progress/NativeCardioProgressPanel.kt`, `StatisticsMetricTile.kt` |

| #441–#446 közös Liquid polish | `StudioStatisticsScreen.kt` + `MeasuredScrollChrome.kt` (`wrapBody`, stable `GlassPillTrack`), `TrainPilotModalBottomSheet.kt` (frozen `GlassScene`, `sheetSceneOpacity/LumaCap`), `GlassContentBackdrop.kt` / `KyantGlass.kt` (pinned blur/refraction), `PersonalPlannerModal.kt`, `WorkoutTabScreen.kt` / `TrainPilotPageLayout.kt` (mergedBlocks), `LiquidGlassPalettes.kt` (Aurora, legacy glass_ice), `GlassOptics.kt`, `KyantMaterialSpec.kt`; célzott tesztek: `LiquidGlassOverlay2812Test`, `GlassScrollChrome2813Test`, `LiquidGlassSegmentedTabsTest`, `ProfileAndRecordLayoutRegressionTest`, `TrainPilotPageLayoutRegressionTest`, `LiquidGlass433PaintTest` |

### Liquid finomhangolás és műveleti jelzések

- Telefonos route- és komponensleltár: [LIQUID_FINAL_AUDIT.md](LIQUID_FINAL_AUDIT.md). Scene, cache és készülékes mérés: [LIQUID_PERFORMANCE_AUDIT.md](LIQUID_PERFORMANCE_AUDIT.md).
- A `com/example/ui/components/OperationFeedback.kt` az eredmény típusához tartozó ikont, folyamatjelzőt, palettaszínt és élő feliratot adja. Az eredmény tulajdonosa az adott szinkron, mentés, visszaállítás vagy szerkesztő.

## Play kiadás és helyengedély

| Funkció | Fájl |
|---|---|
| Telefon/Wear Play-verziópár és belső kód | `app/build.gradle.kts`, `wear/build.gradle.kts` |
| Play-adatlap, négy nyelvű 1.6.3-as „Újdonságok” és GPS-szöveg | `docs/PLAY_LISTING.md`, `docs/play-release-notes/1.6.3.md` |
| Hely-, Health Connect- és előtérszolgáltatás-nyilatkozat forrása; Console kézi ellenőrzőlista | `docs/PLAY_HEALTH_DECLARATIONS_2026-11-13.md` |
