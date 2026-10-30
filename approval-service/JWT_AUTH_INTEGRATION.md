# JWT authentication integration note

The approval controller currently reads the manager ID from `Principal.getName()` and passes it to the service as a `Long`. The request DTO does not accept a manager ID. Future authentication should provide this controller boundary with a principal whose name is the trusted manager ID claim rendered as a decimal ID; do not pass JWT or security types into the service.

Before exposing the controller, the authentication layer must validate the token signature and expiration, require the `MANAGER` role, and map the trusted manager ID claim to the authenticated principal name. Never derive the manager ID from request body or query data.
