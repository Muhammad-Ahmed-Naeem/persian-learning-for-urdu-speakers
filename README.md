# Persian Learning for Urdu Speakers

**فارسی کی پہلی کتاب** is a Windows desktop app for Urdu speakers beginning to learn Persian. Read short Persian dialogues alongside Urdu explanations, look up unfamiliar words in the chapter glossary, and practice what you learned with immediate feedback.

![Student library showing the five demo chapters](docs/screenshots/01-student-library.png)

## Get started

| What you want to do | What to open |
| --- | --- |
| Try the full app on one PC | Start **Persian Learning Server**, then open **Persian Learning Student** and connect to `localhost`. Open **Persian Learning Teacher** on the same PC to explore authoring. |
| Join a class from another PC | Open **Persian Learning Student** and enter the server address your teacher gave you. |
| Set up a classroom server | Install the server package on a trusted Windows PC. Set its advertised hostname to an address students can reach, then start it. |

The Windows packages include Java. The server package also includes a private MySQL instance and loads five demo chapters on first launch. Keep the server window open while students use the app. The teacher workspace runs on the server PC. You can also run the app from the source code with Eclipse or Maven.

[GitHub releases](https://github.com/Muhammad-Ahmed-Naeem/persian-learning-for-urdu-speakers/releases) · [Windows installer guide](https://github.com/Muhammad-Ahmed-Naeem/persian-learning-for-urdu-speakers/blob/iteration-4/packaging/windows/README.md) · [Run from Eclipse or Maven](https://github.com/Muhammad-Ahmed-Naeem/persian-learning-for-urdu-speakers/blob/iteration-4/docs/DEPLOYMENT_GUIDE.md)

## What you'll find inside

- **Read at your pace.** Use the right-to-left book view or switch to continuous scrolling. Lessons include Persian dialogue and reading, Urdu explanations, grammar notes, and examples.
- **Build vocabulary in context.** Each demo chapter has a Persian-to-Urdu glossary.
- **Practice in five formats.** Try multiple choice, vocabulary matching, sentence completion, translation, and Persian typing. Review your score and compare your answers with model answers.
- **Create your own lessons.** Teachers can arrange chapter sections, write bilingual content, manage glossaries, and set up exercises.

The included lessons cover greetings, family, classroom vocabulary, ordering tea, and asking for directions. Together they contain 35 glossary entries and 30 practice questions.

## Architecture

The application uses two tiers. The Swing client handles the interface and calls the server over Java RMI. The server handles authoring, evaluation, and MySQL access. Student connections use a learner-only API. Teacher authoring is available through a separate local endpoint on the server computer.

[Browse the completed Iteration 4 source](https://github.com/Muhammad-Ahmed-Naeem/persian-learning-for-urdu-speakers/tree/iteration-4)

## Screenshots

| Chapter reader | Vocabulary matching |
| --- | --- |
| ![Persian dialogue and Urdu lesson objectives in the book reader](docs/screenshots/02-chapter-reader.png) | ![Matching Persian family terms to their Urdu meanings](docs/screenshots/05-vocabulary-matching.png) |

| Exercise results | Teacher workspace |
| --- | --- |
| ![Urdu results with the learner and model answers side by side](docs/screenshots/09-exercise-results.png) | ![Teacher workspace with five demo lessons and chapter editing controls](docs/screenshots/10-teacher-workspace.png) |

## Credits and licensing

Built as a university software construction project. [Project contributors](https://github.com/Muhammad-Ahmed-Naeem/persian-learning-for-urdu-speakers/graphs/contributors)

The team has yet to select a project license. Bundled third-party components have their own license terms.
