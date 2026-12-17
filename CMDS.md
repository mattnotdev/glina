This file lists every available command, sent by either side of the session. 

# Universal

- `ACK` - acknowledgment response, used as a way to ensure the prior command was received, could be sent by either side of the session. __The acknowledgment command is considered unreliable__, which means it's sent with the sequence number 0, and the sender does not expect an answer back.

- `PING` and `PONG` - used to check if the player or server hasn't timed out. Sent out periodically to make sure the session is 'alive'. `PING` should be met with a `PONG`.

# Client -> Server specific

Commands with an \* at the end require the player to log in first through the `JOIN` command, otherwise they'll just be met with an error message. 

- `JOIN <username>` - command to log in the player, required to enter the game, takes in a username variable. Username must be between 3 and 24 letters.

- `SAY <msg>`\* - broadcasts the player's message to the people in the same room.

- `<direction>`\* - main way of traversal through the world, can only move if it is a valid exit from the current room to the other. One letter abbreviations are also accepted. List of directions:
  - NORTH or N,
  - EAST or E,
  - SOUTH or S,
  - WEST or W,
  - UP or U,
  - DOWN or D

- `LOOK`\* - displays the current room description.

- `DESCRIBE`\* - displays information about the current room you're in, including the name, it's exits and active players in the area.

# Server -> Client specific

- `PRINT` - server sends this for the client to print out in their terminal. Client handles the parsing.

- `ERR` - server sends this out if the received message is malformed or the client attempts using commands they aren't supposed to (like `LOOK` without joining in yet).

# Client

All local commands start with a /. Server does not receive any data, and the commands only work client-side.

- `/quit` - abruptly closes the session, doesn't inform the server about the disappearance directly (although after some time the server will recognize that there's no response from the client, terminating the session, informing others).