# Card dispute orchestration

A card dispute process built on Camunda 8. An AI agent triages the dispute, a decision table picks the route, a person reviews the unclear cases, and the chargeback is filed with the card scheme.

## How it works

1. A dispute comes in with a transaction ID and the cardholder's statement.
2. **Triage:** Claude looks at the transaction, the merchant, the card's recent activity and earlier disputes, and says what kind of dispute it is and how confident it is.
3. **Decide route:** a DMN table decides what happens next:

   | Transaction matches | Category | Confidence | Amount | Route |
   |---|---|---|---|---|
   | false | any | any | any | Manual review |
   | true | Duplicate charge | High | <= 50 | Auto-approve |
   | any | any | any | any | Manual review |

4. **Auto-approve:** the chargeback is filed right away.
   **Manual review:** an analyst checks it in Tasklist and either files the chargeback or rejects it, and the bank is notified.

The rules are my own examples, not real card scheme rules. All data is made up.

## The pieces

- **Camunda 8 Run** (8080) runs the process. Operate and Tasklist are here.
- **dispute-workers** (8081) does the work at each step.
- **mock-card-system** (8083) stands in for the bank's card system.
- **mock-scheme** (8082) stands in for Mastercard or Visa.

In dispute-workers, **workers** hold the business logic, **API clients** handle the calls to other systems, and **records** describe the data.

## Design decisions

- **The rules decide, not the AI.** The agent only classifies. The decision table decides the route, and the agent's reasoning is shown to the analyst.
- **A bad AI answer goes to a person.** If the answer is broken or has unknown values, the dispute goes to manual review.
- **Business errors and technical errors are handled differently.** If a system is down, Camunda retries and then raises an incident. If the transaction doesn't exist, the process takes an error path and tells the bank.
- **No card numbers in the process.** The PAN is fetched only for the filing call, never stored as a variable, and masked if it's ever printed.
- **No double filing.** The scheme rejects a repeat filing for the same reference, and the worker treats that as already done.

## Running it

You need JDK 21, [Camunda 8 Run](https://docs.camunda.io/docs/self-managed/quickstart/developer-quickstart/c8run/) 8.10 and an Anthropic API key.

1. Start Camunda 8 Run. Login for Operate and Tasklist: `demo` / `demo`.
2. Add your key to `dispute-workers/src/main/resources/secrets.properties`:
   ```
   anthropic.api-key=...
   ```
3. Start mock-card-system, mock-scheme and dispute-workers. The process, decision table and form are deployed on startup.
4. Start an instance:
   ```json
   {"transactionId": "tx-1002", "cardholderStatement": "I was charged twice for one coffee."}
   ```

Try these:
- `tx-1002`: duplicate coffee charge, goes through automatically
- `tx-2001`: "I did not make this purchase", goes to manual review
- `tx-9999`: doesn't exist, the bank is told why

## Tests

Run `./mvnw test` in each app. No Camunda or API key needed.

