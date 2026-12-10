Currently WIP, things may change at any time as I see fit

# The message format

Each message sent by the server or client must abide by the format rules, so that the program can interpret the data correctly. Characters must be encoded in UTF-8.

A basic message may look like this:

> seq|command|message

`seq` is the sequence number (helps keep track of which actions were actually received/performed) of the action.

`command` is the requested command, for example, `say`, `north` or `look`. A list of compatible commands will eventually be added in here, or in a seperate file.

`message` is the payload of the message. Can be left empty for certain actions (`north`, `look`, etc.). Should never exceed `MAX_LENGTH`B (`MAX_LENGTH` listed below, could be changed later); messages which are longer should return a proper response.

So, example commands received by the server may present like so:

`1|join|Juni`

`2|look|`

Any incorrectly parsed messages should not crash the server, at most they should just be ignored.

# Limitations

`MAX_LENGTH` = 1024; default maximum amount of bytes which can be sent via one message.