CREATE USER users WITH PASSWORD 'userspassword';
CREATE DATABASE user_db OWNER users;

CREATE USER auth WITH PASSWORD 'authpassword';
CREATE DATABASE auth_db OWNER auth;

CREATE USER orders WITH PASSWORD 'orderspassword';
CREATE DATABASE order_db OWNER orders;