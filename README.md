# glina

A simple MUD game server using UDP, mostly for the purposes of study.

Features a few rooms, if you're in a room with another player, you can talk to them.

Information about the protocol can be seen [here](PROTOCOL.md).

List of commands can be read through [here](CMDS.md).

## Running the client

On UNIX systems, you can run the provided shell script `./runclient.sh` while at the root of the project. Or, if you prefer, you can just compile and run it manually with the Maven config.

By default the client attempts reaching out to the default address `localhost:4445`. If the server runs on a different address, you can change it by providing the desired IP and port through the arguments, ex. `./runserver.sh localhost 5050`.

By default, the client does it's best to parse received data, making it prettier, but also obfuscating a couple of calls. A verbose mode can be toggled by changing a variable in [the helper class](src/main/java/dev/karny/glina/Helper.java).

## Running the server

On UNIX systems, you can run the provided shell script `./runserver.sh` while at the root of the project. Or, if you prefer, you can compile and run it manually with the Maven config.

By default, the server runs on `localhost:4445`, but the port can be changed by tacking on an argument, ex. `./runserver.sh 5050`.

The server has two additional modes which, by default, are turned off.

`-l` toggles the packet loss mode, making the server drop around 30% of sent packets, on purpose, for debugging needs.

`-d` toggles the duplicate packet mode, where there's a 20% chance of the server sending two identical packets at once, again, for debugging purposes.