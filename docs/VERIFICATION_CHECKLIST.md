# Iteration 4 two-machine verification checklist

Run the server on one machine and the Swing client on another, using `docs/DEPLOYMENT_GUIDE.md`. Leave the result column blank until that run is observed. Automated tests cover the rows marked "also automated"; the two-machine column is still filled by hand.

| # | Acceptance criterion | How to check | Result |
|---|---|---|---|
| 1 | The Swing client runs without the database, DAL, BOs, or evaluation code. | Open `target/persian-learning-app-1.0-SNAPSHOT-client.jar` and confirm those packages are absent. Start the client on a machine that has no MySQL password. | |
| 2 | The RMI server, BLL, evaluation, DAL, and database run on the other machine. | Start only the server jar there. Create a chapter from the client and find that row in the server database. | |
| 3 | The client reads and saves only through the remote facade. | Stop the server. The open client cannot load or save. Start the server again and reconnect. | |
| 4 | Shared contracts live in the contract jar, without presentation or persistence code. | Open `target/persian-learning-app-1.0-SNAPSHOT-contract.jar` and confirm it has the remote interface and DTOs only. | |
| 5 | Persian and Urdu text survives the remote call. | Create a chapter titled سلام and a glossary row کتاب / کتاب. Read both back on the client. Also automated. | |
| 6 | The exercise screen does not show correct options, pairs, model answers, or accepted alternatives. | Open an exercise before submitting. Confirm the model text is not on screen. Also automated. | |
| 7 | All 12 use cases still behave through RMI. | Chapters, structure, content, glossary, five question types, learner reading, exercise delivery, and results all work from the client. Also automated. | |
| 8 | Local and remote scores match. | Submit the same answers twice, including an unanswered question, and compare the scores. Also automated. | |
| 9 | Scoring runs on the server. | The client jar has no evaluation classes. The result appears only after submit. | |
| 10 | Remote calls do not freeze the Swing window. | While a chapter list is loading, move the window. It still paints. | |
| 11 | Registry, connection, and server failures show a clear message and the client stays open. | Use a wrong host, a closed port, a wrong service name, then stop the server mid-read. Also automated. | |
| 12 | An unknown submission is not shown as success and is not sent again automatically. | Disconnect during submit. The typed answers remain. The client does not submit them by itself. Also automated. | |
| 13 | A rejected save does not leave a partial record or a success message. | Save a blank title. The old title is still the one stored. | |
| 14 | Four clients can work at once without mixing attempts or overwriting the same chapter version. | Open four clients. Two read, two edit different chapters, two edit one chapter, and two submit different exercises. Also automated. | |
| 15 | A classmate can configure and launch the artifacts from the deployment guide. | Follow the guide on two machines without extra steps. | |
| 16 | The JUnit 5 suite for this work package passes without Mockito. | Run the tests under `src/test/java/com/persianlearning/deploy`. | |
| 17 | The Iteration 1 through 4 test suite passes. | Run `mvn test` from the project folder. | |

## Manual only

These checks need a person and two machines, or a real MySQL server. The automated restart test restarts the RMI service against the same committed in-memory store so it does not require a database install.

- Two physical machines and the classroom firewall for ports 1099 and 1100.
- Swing staying responsive while a remote call is in progress.
- A real MySQL restart that still shows the saved chapters, glossary rows, and questions.
- The full `mvn test` run of Iterations 1 through 3 together with these tests.
