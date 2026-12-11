# Persian Learning for Urdu Speakers

<img align="right" alt="Persian Learning app icon" width="100" src="https://raw.githubusercontent.com/Muhammad-Ahmed-Naeem/persian-learning-for-urdu-speakers/iteration-4/src/main/resources/images/app-icon-128.png">

**فارسی کی پہلی کتاب** is a Windows desktop app that teaches beginner Persian through Urdu. Learners read Persian passages with Urdu explanations, look up vocabulary in context, and practice what they read. Teachers build and maintain the same chapters in a separate workspace.

![Student library showing the five demo chapters](docs/screenshots/01-student-library.png)

## Get started

1. Install **Persian Learning Server** on the PC that will host the lessons. Open it and wait for **Online**. The first launch initializes the bundled MySQL database and loads five demo chapters.
2. Install **Persian Learning Student**. At first launch, use `localhost` for the same PC or enter the classroom server address and registry port.
3. On the server PC, open **Persian Learning Teacher** from the Start menu to create and edit lessons. Keep the server window open while either app is connected.

Windows x64 packages include Java 21. The server installer also includes MySQL. To build or evaluate the source, use the completed `iteration-4` branch.

[GitHub releases](https://github.com/Muhammad-Ahmed-Naeem/persian-learning-for-urdu-speakers/releases) · [Windows installation guide](https://github.com/Muhammad-Ahmed-Naeem/persian-learning-for-urdu-speakers/blob/iteration-4/packaging/windows/README.md) · [Run from Eclipse or Maven](https://github.com/Muhammad-Ahmed-Naeem/persian-learning-for-urdu-speakers/blob/iteration-4/docs/DEPLOYMENT_GUIDE.md)

## Student experience

- **Browse and read.** Open a chapter from the Urdu library and read in a right-to-left book view with page turns or in a continuous reading view. Lessons can combine objectives, Persian dialogue and reading, Urdu explanations, grammar, and examples.
- **Look up vocabulary.** Use a chapter's Persian-to-Urdu glossary while studying, then practice retrieving the meanings in a matching exercise.
- **Practice in five formats.** Answer multiple-choice questions, match Persian words to Urdu meanings, complete sentences, translate, and practice typing Persian. The question list shows where you are and which questions have answers.
- **Review your work.** Submit the exercise to see your total score and the result for each question. Compare your answer with the model answer, then return to the lesson or the library.

## Teacher workspace

| Area | What you can do |
| --- | --- |
| Overview | Create, rename, delete, and refresh chapters. |
| Structure and content | Arrange a chapter's sections, then write and save the Persian and Urdu lesson text for each section. |
| Glossary | Add, edit, and remove Persian vocabulary with Urdu meanings. |
| Exercise settings | Choose the exercise types that appear in each chapter. |
| Question editors | Author multiple-choice options, matching pairs, sentence blanks, translation answers, and Persian typing prompts. Supply model answers or accepted alternatives where the exercise supports them. |

## Included curriculum

| Lesson | Focus |
| --- | --- |
| Greetings and introductions | Greet someone, introduce yourself, and ask how they are. |
| Family and relationships | Name family members and describe relationships. |
| The classroom | Recognize classroom objects and use common classroom phrases. |
| Ordering tea | Order politely and recognize everyday café vocabulary. |
| Finding your way | Ask for directions and understand common replies. |

The five chapters include **35 glossary entries** and **30 practice questions** across all five exercise formats.

## Architecture

The first three project iterations ran the presentation, business, and data access layers in one desktop application. Iteration 4 kept those layer boundaries and deployed them across **two tiers**. The Swing apps run on the client tier. The server tier hosts the RMI endpoints, business rules, answer evaluation, data access, and MySQL.

```mermaid
flowchart LR
    Student["Student app · Swing"] -->|Java RMI| Learner["Learner endpoint"]
    Teacher["Teacher workspace · Swing"] -->|Local Java RMI| Author["Teacher endpoint"]
    Learner --> BLL["Business logic and evaluation"]
    Author --> BLL
    BLL --> DAL["Data access layer · JDBC"]
    DAL --> DB[("MySQL")]
```

The client and server share typed RMI contracts and DTOs. The learner endpoint exposes lesson and practice operations. The teacher endpoint stays on loopback, so authoring runs on the trusted server PC. The Windows server window shows connection settings, startup and database status, and logs.

| Design pattern | Where it helps |
| --- | --- |
| Abstract Factory | The data layer obtains related DAO implementations through a factory. |
| Facade | The business and data access facades give callers a consistent API across chapter, glossary, and exercise operations. |
| Proxy and Adapter | The RMI client gateway and teacher facade carry existing presentation calls across the network. The server-side service adapts those calls to the business layer. |
| Observer | UI components react to model and session changes through observer notifications. |

[Browse the Iteration 4 source](https://github.com/Muhammad-Ahmed-Naeem/persian-learning-for-urdu-speakers/tree/iteration-4)

## Screenshots

| Chapter reader | Vocabulary matching |
| --- | --- |
| ![Persian dialogue and Urdu lesson objectives in the book reader](docs/screenshots/02-chapter-reader.png) | ![Matching Persian family terms to their Urdu meanings](docs/screenshots/05-vocabulary-matching.png) |

| Exercise results | Teacher workspace |
| --- | --- |
| ![Urdu results with the learner and model answers side by side](docs/screenshots/09-exercise-results.png) | ![Teacher workspace with five demo lessons and chapter editing controls](docs/screenshots/10-teacher-workspace.png) |

| Windows setup | Server dashboard |
| --- | --- |
| ![Setup completion with desktop shortcut and launch options](docs/screenshots/11-windows-setup.png) | ![Online server with the student connection address, MySQL status, and activity log](docs/screenshots/12-server-dashboard.png) |

## Credits and licensing

Built as a university software construction project. The team has yet to select a project license. Bundled third-party components have their own license terms. [Project contributors](https://github.com/Muhammad-Ahmed-Naeem/persian-learning-for-urdu-speakers/graphs/contributors)
