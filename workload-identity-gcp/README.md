# WorkOS workload identity for Google Cloud

Lets the [WorkOS Kotlin SDK](../README.md#workload-identity) authenticate from Google Cloud without a stored API key. The provider asks the metadata server for an identity token for the workload's default service account, which the SDK exchanges for a WorkOS access token.

## Installation

Replace `VERSION` with the latest release of each artifact on Maven Central. This artifact is versioned separately from the SDK.

```kotlin
dependencies {
  implementation("com.workos:workos:VERSION")
  implementation("com.workos:workos-workload-identity-gcp:VERSION")
}
```

## Usage

```kotlin
import com.workos.workloadidentity.WorkloadIdentity
import com.workos.workloadidentity.WorkloadIdentityCredentials
import com.workos.workloadidentity.gcp.gcpMetadata

val credentials = WorkloadIdentityCredentials(
  identityTokenProvider = gcpMetadata("urn:workos:client:client_123"),
  clientId = "client_123",
  tokenUrl = "https://auth.example.com/oauth2/token",
  environmentId = "environment_123",
)
val workos = WorkloadIdentity.client(credentials)
```

The argument is the audience the token is issued for. That is the audience of the client, `urn:workos:client:<client_id>`, which WorkOS sets from the client ID.

It works wherever the metadata server is reachable: Compute Engine, GKE, Cloud Run, Cloud Functions and App Engine. From Java, the factory is `GcpMetadata.gcpMetadata(audience)`.

The request to the metadata server never goes through a proxy, whatever the JVM's proxy settings are. That server exists only inside the workload's own VM or container, so a proxy cannot reach it.

See [Workload identity](../README.md#workload-identity) in the SDK's README for every setting and for error handling.
