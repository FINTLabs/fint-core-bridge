# Fint-core-bridge

This application acts as a bridge between core1 and core2 for the core1 adapters. Because we want to turn off core1, this
application will transform the data and send it to core2.

Very simplified, the bridge acts like this:

```mermaid
sequenceDiagram
    participant c1 as core1-adapter
    participant bridge
    participant ag as adapter-gateway
    c1 ->> bridge: register
    bridge ->> c1: please give data
    c1 ->> bridge: data (core1 format)
    bridge ->> bridge: convert core1 format to core2 format
    bridge ->> ag: data (core2 format)
```

The bridge will try to mimic the behavior of core1 as much as possible. The adapters will not need to change anything.


## Architecture
We follow the architecture of core2. There is one bridge for each county. 

```mermaid
flowchart LR
    subgraph county_a["County A"]
        direction LR
        a1["core1-adapter A1"]
        a2["core1-adapter A2"]
        ba["bridge A"]
        ga["adapter-gateway A"]

        a1 -->|core1 data| ba
        a2 -->|core1 data| ba
        ba -->|core2 data| ga
    end

    subgraph county_b["County B"]
        direction LR
        b1["core1-adapter B1"]
        b2["core1-adapter B2"]
        bb["bridge B"]
        gb["adapter-gateway B"]

        b1 -->|core1 data| bb
        b2 -->|core1 data| bb
        bb -->|core2 data| gb
    end
```