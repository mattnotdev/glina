Currently WIP, things may change at any time as I see fit

# The message format

Each message sent by the server or client must abide by the format rules, so that the program can interpret the data correctly. Characters must be encoded in UTF-8.

A basic message may look like this:

> seq|command|message

`seq` is the sequence number (helps keep track of which actions were actually received/performed) of the action. If the sequence number equals 0, it means it's an 'unreliable' message - client or server don't await a response, meaning it's less important and can fail.

`command` is the requested command, for example, `say`, `north` or `look`. A list of compatible commands is listed [in CMDS.md](CMDS.md) 

`message` is the payload of the message. Can be left empty for certain actions (`north`, `look`, etc.). Should never exceed `MAX_LENGTH`B (`MAX_LENGTH`'s default value is 1024, could be changed in the [the helper class](src/main/java/dev/karny/glina/Helper.java)); messages which are longer should return a proper response.

So, example commands received by the server may present like so:

`1|join|Juni`

`2|look|`

Any incorrectly parsed messages should not crash the server, at most they should just be ignored.

Any messages sent from the client starting with `/` are local only, they do not query the server. Stuff like `/quit` which terminates the session instantly, or `/help` which lists the available backslash commands. [todo]

# Limitations

`MAX_LENGTH` = 1024; default maximum amount of bytes which can be sent via one message.