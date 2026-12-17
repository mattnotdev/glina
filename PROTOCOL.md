# The message format

Each message sent by the server or client must abide by the format rules, so that the program can interpret the data correctly. Characters must be encoded in UTF-8.

A basic message may look like this:

> seq|command|message

`seq` is the sequence number (helps keep track of which actions were actually received/performed) of the action. If the sequence number equals 0, it means it's an 'unreliable' message, meaning it doesn't need a response back. Sequence numbers above 0 are considered 'reliable', and request the recipient to send back an ACKnowledgment command, with the appropriate sequence number. This is supposed to protect the order of things happening in the world, and should protect from data loss or reduplication. If the recipient fails to send back an ACK [`MAX_RETRIES`](src/main/java/dev/karny/glina/Helper.java) number of times, the recipient is declared as having timed out.

`command` is the requested command, for example, `SAY`, `NORTH` or `LOOK`. A list of compatible commands is listed [in CMDS.md](CMDS.md). If the server receives an unrecognized command, it informs the client about the fact.

`message` is the payload of the message. Can be left empty for certain actions (`NORTH`, `LOOK`, etc.). Should never exceed `MAX_LENGTH`B (from the [the helper class](src/main/java/dev/karny/glina/Helper.java)).

So, example commands received by the server may present like so:

`1|join|Juni`

`2|look|`

Any incorrectly parsed messages should not crash the server, at most they should just be ignored.

Any messages sent from the client starting with `/` are local only, they do not query the server. Stuff like `/quit` which terminates the session instantly.