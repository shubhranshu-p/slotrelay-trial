# Build SlotRelay yourself in one week

This guide is for you if you know Java and nothing else yet. You will learn MySQL, Spring Boot, Spring Security and JUnit 5 while you build, one small working piece a day.

## Start here

| When | What works at the end | What you learn |
| --- | --- | --- |
| [Before day 1](before-day-1.md) | Everything is installed | The words you will hear all week |
| [Day 1](day-1.md) | The app starts and creates five tables | MySQL, Maven, Spring Boot, JPA |
| [Day 2](day-2.md) | You can see free slots over the web | REST, controllers, services, DTOs |
| [Day 3](day-3.md) | Nobody gets in without a token | Spring Security, JWT, BCrypt |
| [Day 4](day-4.md) | Two people cannot book the same slot | Transactions, race conditions, row locks |
| [Day 5](day-5.md) | The first person waiting gets a cancelled slot | FIFO queues |
| [Day 6](day-6.md) | One command proves it all | JUnit 5, threads |
| [Day 7](day-7.md) | Your project is on GitHub | Explaining your work |
| [After day 7](swagger.md) | A page shows your whole API | Swagger, OpenAPI |

Keep these open:

- [MySQL from zero](mysql-basics.md), for day 1
- [When you are stuck](when-you-are-stuck.md), for error messages and what to do if you fall behind
- [Interview answers](interview.md), for day 7 and after
- [77 interview questions with answers](interview-questions.md), for practice after day 7
- [All videos](videos.md), in one list

## How to work each day

1. **Watch** the videos. Type along instead of only watching.
2. **Read** the new ideas and the code to understand.
3. **Build** the steps in order. Try each one yourself first.
4. **Check.** Run the check at the end. Do not start the next day until it passes.
5. **Explain** the day aloud, without looking.
6. **Commit** your work with git.

## How long it takes

Each day is planned for 4 to 5 hours, including the videos. These times are estimates for a beginner, so do not worry if you are slower. With about 2 hours a day, take two days for each one.

The checks were tried with Java 17 and MySQL 8.0 on Linux, but not on a Mac. The Swagger page was added later, and its steps were checked against the library's source code but not run.
