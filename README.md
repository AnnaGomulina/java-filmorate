# java-filmorate
Template repository for Filmorate project.

## Схема базы данных в QuickDBD 

![схема](QuickDBD-export.svg)

Film
------------
id PK int64
name varchar(200)
description varchar(200)
releaseDate date
duration int64
rating_id int64 FK >- Rating.id

Genre
-
id PK int64
name varchar(200)


Rating
-
id PK int64
name varchar(200)

FilmGenre
----
genre_id int64 FK >- Genre.id
film_id int64 FK >- Film.id


User
----
id PK int64
email varchar(200)
login varchar(200)
name varchar(200)
birthday date

FriendRelation
----
user1 PK int64 FK >- User.id
user2 PK int64 FK >- User.id
status varchar(200)

FilmLikesUser
----
film_id int64 FK >- Film.id
user_id int64 FK >- User.id

## Примеры запросов

```sql
SELECT *
FROM Film AS f
JOIN Rating AS r ON f.rating_id = r.id;

SELECT *
FROM User
WHERE EXTRACT(YEAR FROM birthday) > 2000;

SELECT f.name
FROM User AS u
JOIN FilmLikesUser AS flu ON u.id = flu.user_id
JOIN Film AS f ON flu.film_id = f.id
WHERE u.id = 1;
```