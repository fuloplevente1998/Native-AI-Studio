INSERT INTO workout_history VALUES ('w','workout-key','sync-id','2026-01-01T10:00:00Z','2026-01-01T10:01:00Z',1767261600000,1767261660000,60,'p','Test','day','Test day','schedule',0,'phone',1,3,NULL,0,0,100.0,1,1,5,0,'[]',NULL,NULL,NULL,NULL,NULL,'{"id":"w"}');
INSERT INTO workout_history_exercises VALUES (9,'w','ex','Test','Test','weight','reps','strength',0,NULL,0);
INSERT INTO workout_history_sets VALUES (10,'set','w',9,'ex',1,20.0,'5',NULL,NULL,NULL,1,NULL,NULL,'route-reference');
INSERT INTO workout_photos VALUES ('photo','w','test','2026-01-01T10:00:00Z',1,20,20,50,'drive-id',NULL);
INSERT INTO body_weights VALUES ('weight','2026-01-01','2026-01-01',72.5,1,'{}');
INSERT INTO history_tombstones VALUES ('removed','old-key','["removed"]',42);
INSERT INTO kv_documents VALUES ('sample','{"ok":true}',1);
