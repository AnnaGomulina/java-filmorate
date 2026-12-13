# java-filmorate
Template repository for Filmorate project.

## Схема базы данных в dbdiagram.io. 

![схема](Схема%20БД.PNG)

```dbml
Table mpa {
id integer [primary key, increment]
name varchar(200) [not null]
}

Table genre {
id integer [primary key, increment]
name varchar(200) [not null]
}

Table director {
id integer [primary key, increment]
name varchar(200) [not null]
}

Table film {
id integer [primary key, increment]
name varchar(200) [not null]
description varchar(200)
release_date date [not null]
duration integer [not null]
mpa_id integer
}

Table users {
id integer [primary key, increment]
email varchar(200) [not null, unique]
login varchar(200) [not null, unique]
name varchar(200) [not null]
birthday date [not null]
}

Table film_genre {
genre_id integer [primary key, not null]
film_id integer [primary key, not null]
}

Table film_director {
director_id integer [primary key, not null]
film_id integer [primary key, not null]
}

Table friendship {
from_user_id integer [primary key, not null]
to_user_id integer [primary key, not null]
}

Table film_like {
film_id integer [primary key, not null]
user_id integer [primary key, not null]
}

Table reviews {
review_id integer [primary key, increment]
content varchar(2000) [not null]
is_positive boolean [not null]
user_id integer [not null]
film_id integer [not null]
useful integer [not null, default: 0]
}

Table review_like {
review_id integer [primary key, not null]
user_id integer [primary key, not null]
is_positive boolean [not null]
}

Table event {
event_id integer [primary key, increment]
timestamp bigint [not null]
user_id integer [not null]
event_type varchar(20) [not null]
operation varchar(20) [not null]
entity_id integer [not null]
}

Ref: film.mpa_id > mpa.id
Ref: film_genre.genre_id > genre.id
Ref: film_genre.film_id > film.id [delete: cascade]
Ref: film_director.director_id > director.id [delete: cascade]
Ref: film_director.film_id > film.id [delete: cascade]
Ref: friendship.from_user_id > users.id [delete: cascade]
Ref: friendship.to_user_id > users.id [delete: cascade]
Ref: film_like.film_id > film.id [delete: cascade]
Ref: film_like.user_id > users.id [delete: cascade]
Ref: reviews.user_id > users.id [delete: cascade]
Ref: reviews.film_id > film.id [delete: cascade]
Ref: review_like.review_id > reviews.review_id [delete: cascade]
Ref: review_like.user_id > users.id [delete: cascade]
Ref: event.user_id > users.id [delete: cascade]
```

## Примеры запросов

```sql
SELECT f.*, m.name AS mpa_name
FROM film AS f
JOIN mpa AS m ON f.mpa_id = m.id;
```

Пользователи, родившиеся после 2000 года:

```sql
SELECT *
FROM users
WHERE EXTRACT(YEAR FROM birthday) > 2000;
```

Все фильмы, которые лайкнул пользователь с id = 1:

```sql
SELECT f.name
FROM users AS u
JOIN film_like AS fl ON u.id = fl.user_id
JOIN film AS f ON fl.film_id = f.id
WHERE u.id = 1;
```

Топ-5 популярных фильмов (по количеству лайков):

```sql
SELECT f.id, f.name, COUNT(fl.user_id) AS likes_count
FROM film AS f
LEFT JOIN film_like AS fl ON f.id = fl.film_id
GROUP BY f.id, f.name
ORDER BY likes_count DESC
LIMIT 5;
```

Общие друзья пользователя с id = 1 и пользователя с id = 2:

```sql
SELECT u.id, u.name
FROM users AS u
JOIN friendship AS fr1 ON u.id = fr1.to_user_id
JOIN friendship AS fr2 ON u.id = fr2.to_user_id
WHERE fr1.from_user_id = 1
  AND fr2.from_user_id = 2;
```
