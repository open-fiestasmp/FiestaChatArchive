# FiestaChatArchive

A Paper plugin for public chat records and a notice shown when players join.
It requires Java 21 and Paper 1.21 or newer. AuthMe and EssentialsChat are optional.

Public messages are written with the sender and UTC timestamp to
`plugins/FiestaChatArchive/public-chat.jsonl`. The file is readable by the server
account only. When EssentialsChat is installed, the plugin records its global
chat event. Otherwise it uses Paper's chat event. Private messages, mail,
helpop and chat commands are excluded.

The notice explains that staff may review public chat and that memorable
public messages may appear in the server list with their sender's name.
With AuthMe installed, the notice is sent after authentication. The plugin
does not provide end-to-end encryption. Server operators should disable raw
command logging and private-message spying on the server and proxy. Other
plugins and external services can still log messages independently.

## Build and test

Set `PLUGIN_API_CLASSPATH` to the Paper API libraries, Gson, AuthMe and
EssentialsX/EssentialsChat API JARs, then run `./build.sh`. The JAR is written to
`build/plugin.jar`.

Run `./test.sh` with the same classpath to check command filtering, archive
contents and file permissions.
