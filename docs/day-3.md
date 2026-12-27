# Day 3: sign up, log in and JWT

[Day 2](day-2.md) · [All days](README.md) · [Day 4](day-4.md)

**Goal:** nobody can use the API without a valid token, and only an admin can add courts.

## Plan for the day

| Part | What | About |
| --- | --- | --- |
| Watch | Three videos | 95 min |
| Read | New ideas, and the code to understand | 25 min |
| Build | The steps below | 2 h |
| Finish | Run the check and commit | 30 min |

## Watch

- [Spring Security Made EASY](https://www.youtube.com/watch?v=nhsdPVXhbHo) (ByteMonk, 10 min), for the big picture
- [Json Web Token (JWT) Explained from Scratch](https://www.youtube.com/watch?v=p9ciQoR47jo) (The Curious Coder, 51 min), for the idea
- [Secure your REST APIs with Spring Security and Symmetric Key Encryption](https://www.youtube.com/watch?v=66DtzkhBlSA) (Dan Vega, 28 min), for one shared secret key, which is also what SlotRelay uses

## New ideas

- **Authentication** asks "who are you?". **Authorization** asks "are you allowed to do this?".
- **Spring Security** is a guard that stands in front of your controllers. A refused request never reaches your code.
- **A JWT has three parts:** a header, the data and a signature. SlotRelay's data holds the user's id (`sub`), their role, and when the token was issued and expires.
- **Signed is not secret.** Anyone can read a JWT, so never put a password in one. But nobody can change it without the server's key, because the signature would no longer match.
- **Stateless** means the server keeps no list of who is logged in. Each request brings its own token.
- **BCrypt** turns a password into a hash that cannot be turned back. The database stores only the hash.
- **401 or 403?** 401 means "I don't know who you are". 403 means "I know you, but you may not do this".

## Code to understand

This part of `SecurityConfig` is the guard at the door. Rules are checked from top to bottom, and the first match wins.

```java
.csrf(csrf -> csrf.disable())            // only needed for logins kept in cookies
.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
.authorizeHttpRequests(auth -> auth
        .requestMatchers("/api/auth/**", "/error").permitAll()              // anyone
        .requestMatchers(HttpMethod.POST, "/api/courts/**").hasRole("ADMIN") // admins
        .anyRequest().authenticated())                                      // logged in
.oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))        // check the JWT
```

What happens at login:

1. `AuthController` receives the email and password.
2. `AuthService` finds the user and compares the password with the stored hash.
3. `TokenService` makes a signed token with the user's id and role.
4. From then on, the user sends `Authorization: Bearer <token>` with every request.

## Build

1. Add the `spring-boot-starter-oauth2-resource-server` dependency. The name is long, but it is simply Spring's built-in JWT support.
2. Write `User`, `Role` and `UserRepository`.
3. Write `SecurityConfig`. It lists who may call what, and it creates the `JwtEncoder` (makes tokens), the `JwtDecoder` (checks them) and the `PasswordEncoder`.
4. Write `TokenService`, which makes a token that lasts 60 minutes.
5. Write `AuthService` and `AuthController` with register and login, and the DTOs `RegisterRequest`, `LoginRequest` and `TokenResponse`.
6. Add the parts you left out: the admin user in `DataSeeder`, and the wrong password case in `GlobalExceptionHandler`.

## Check

```bash
curl -i localhost:8080/api/courts

curl -X POST localhost:8080/api/auth/register -H "Content-Type: application/json" \
  -d '{"name":"Asha","email":"asha@example.com","password":"password123"}'

ASHA=paste-the-token-here
curl localhost:8080/api/courts -H "Authorization: Bearer $ASHA"
```

- [ ] Without a token: 401
- [ ] With Asha's token: the list of courts
- [ ] Asha adds a court: 403
- [ ] The admin (`admin@slotrelay.test`, `admin12345`) logs in and adds a court: 201
- [ ] Login with a wrong password: 401

## Before you stop

Close the code and answer these aloud:

- What is inside a SlotRelay token? What must never be in one?
- What happens to a request without a token?
- What is the difference between 401 and 403?

Then save your work:

```bash
git add .
git commit -m "Add registration, login and JWT security"
```

Something not working? See [when-you-are-stuck.md](when-you-are-stuck.md).

[Day 2](day-2.md) · [All days](README.md) · [Day 4](day-4.md)
