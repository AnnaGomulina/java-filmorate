# java-filmorate
Template repository for Filmorate project.

## Схема базы данных в QuickDBD 

![схема](Схема БД.svg)

Mpa
-
id PK integer
name varchar(200)

Genre
-
id PK integer
name varchar(200)

Film
------------
id PK integer
name varchar(200)
description varchar(200)
release_date date
duration integer
mpa_id integer FK >- Mpa.id

film_genre
----
genre_id PK integer FK >- Genre.id
film_id PK integer FK >- Film.id

users
----
id PK integer
email varchar(200)
login varchar(200)
name varchar(200)
birthday date

friendship
----
from_user_id PK integer FK >- users.id
to_user_id PK integer FK >- users.id

film_like
----
film_id PK integer FK >- Film.id
user_id PK integer FK >- users.id

reviews
------
review_id PK integer
content varchar(2000)
is_positive boolean
user_id integer FK >- users.id
film_id integer FK >- Film.id
useful integer

review_like
----
review_id PK integer FK >- reviews.review_id
user_id PK integer FK >- users.id
is_positive boolean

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
