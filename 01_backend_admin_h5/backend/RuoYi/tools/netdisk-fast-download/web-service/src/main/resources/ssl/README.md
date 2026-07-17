# Local TLS material

The original workspace used local certificate files in this directory. Private
keys and certificates are intentionally excluded from the public repository.

For HTTPS development, generate your own certificate pair and keep it outside
Git. For production, terminate TLS at a reverse proxy such as Nginx instead of
shipping a private key with the application.
