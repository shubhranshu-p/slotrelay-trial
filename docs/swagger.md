# After day 7: a page that shows your whole API

[Day 7](day-7.md) · [All days](README.md) · [Interview answers](interview.md)

**Goal:** you open one address and see every endpoint of SlotRelay, and you can try them there without Postman.

Do this after day 7, when everything else works.

## Plan

| Part | What | About |
| --- | --- | --- |
| Read | New ideas | 10 min |
| Build | The steps below | 30 min |
| Finish | Run the check and commit | 20 min |

## New ideas

- **OpenAPI** is a standard way to describe a REST API as JSON: its addresses, what they need and what they answer.
- **Swagger UI** is a web page that reads this JSON and shows it with buttons to try each request.
- **springdoc** is the library that joins them to Spring Boot. It reads your controllers when the app runs, so the page always matches your code.

## Build

1. Add this to the dependencies in `pom.xml`. Spring Boot does not choose the version of this library for you, so you write it yourself:

```xml
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
    <version>2.10.1</version>
</dependency>
```

2. In `SecurityConfig`, let everyone open the page. Put this next to the other `permitAll` lines, above `anyRequest()`:

```java
.requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
```

3. Write `OpenApiConfig` in the package `config`. It names the API and adds an **Authorize** button for the token:

```java
@Configuration
@OpenAPIDefinition(
        info = @Info(title = "SlotRelay API", version = "1.0", description = "Court booking and waitlist"),
        security = @SecurityRequirement(name = "token"))          // every address needs the token
@SecurityScheme(name = "token", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
}
```

For the imports, choose the ones that start with `io.swagger.v3.oas.annotations`.

4. In `AuthController`, put `@SecurityRequirements` above `register` and above `login`. With nothing in brackets, it means "no token needed here".
5. Add this test to `ApiFlowTest`:

```java
@Test
void swaggerOpensWithoutLoggingIn() throws Exception {
    mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
            .andExpect(jsonPath("$.paths['/api/bookings']").exists());
}
```

## Check

Start the app and open http://localhost:8080/swagger-ui.html.

- [ ] You see the auth, booking, court and waitlist controllers
- [ ] Open `GET /api/courts`, press **Try it out**, then **Execute**: 401, because you have no token yet
- [ ] Run `POST /api/auth/register` with a new email. The answer contains a token
- [ ] Press **Authorize**, paste the token without the word `Bearer`, and run `GET /api/courts` again: 200 and the list of courts
- [ ] `./mvnw test` still passes, with one test more than before

## Say this in an interview

**What is the difference between Swagger and OpenAPI?**
"OpenAPI is the standard that describes an API. Swagger UI is a tool that shows that description as a web page."

**The page is public. Is that safe?**
"It shows only the list of addresses. The data still needs a token, because Spring Security checks every request. On a real public site I would turn it off with `springdoc.swagger-ui.enabled=false` and `springdoc.api-docs.enabled=false`."

**Why not only Postman?**
"Postman is good for my own testing. Swagger is made from the code, so another developer always sees the current API without asking me."

## Before you stop

Close the code and answer these aloud:

- Where does the page get its list of addresses from?
- Why do `register` and `login` have `@SecurityRequirements`?
- What happens if you forget the line in `SecurityConfig`?

Then save your work:

```bash
git add .
git commit -m "Add Swagger page"
```

Something not working? See [when-you-are-stuck.md](when-you-are-stuck.md).

[Day 7](day-7.md) · [All days](README.md) · [Interview answers](interview.md)
