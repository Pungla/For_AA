-- когда по карточке последний раз отправляли push (чтобы не напоминать дважды об одном сроке)
alter table cards add column notified_at timestamp with time zone;
alter table cards add column transcription varchar(100);

alter table dictionary_words add column transcription varchar(100);

-- интервалы первого повторения, которые пользователь может поменять в настройках
alter table user_settings add column again_minutes int not null default 10;
alter table user_settings add column hard_days int not null default 1;
alter table user_settings add column good_days int not null default 3;
alter table user_settings add column easy_days int not null default 7;

alter table users add column role varchar(20) not null default 'USER';
