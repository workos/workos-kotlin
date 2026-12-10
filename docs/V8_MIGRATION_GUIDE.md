# V8 Migration Guide

This guide lists the breaking changes between `workos-kotlin` 7.7.0 and 8.0.0. For each change, it shows how to update your code.

## At a Glance

- Acronyms in generated names have a new letter case. For example, `SSOTokenResponse` is now `SsoTokenResponse`.
- Version 8.0.0 removes `workos.pipesProvider`. Its two functions are now on `workos.pipes`, with new names.
- Four Directory Sync functions have a different signature. Four new functions have the signatures of 7.7.0.
- Three properties can now be `null`.
- Four model classes are now type aliases. This changes Java code and compiled binaries, but not Kotlin source.

The JSON that the SDK sends and reads does not change. JSON property names and the wire values of enum constants stay the same.

## How to Upgrade

1. Change the version of the `com.workos:workos` dependency to `8.0.0`.
2. Build your application.
3. Correct each compiler error. The table below shows the applicable section for each error.
4. Find each call of `directorySync.listGroups` and `directorySync.listUsers`. Read section 3, because the compiler gives no error for some of these calls.
5. Build your application again. Then run your tests.

| Compiler message | Section |
| --- | --- |
| `Unresolved reference 'SSOTokenResponse'` | 1 |
| `Unresolved reference 'listJWTTemplate'` | 1 |
| `Unresolved reference 'pipesProvider'` | 2 |
| `Argument type mismatch: actual type is 'String', but 'RequestOptions?' was expected` | 3 |
| A deprecation warning for `listGroups`, `getGroup`, `listUsers` or `getUser` | 3 |
| `Return type mismatch: expected 'String', actual 'String?'` | 4 |

Version 8.0.0 is not binary compatible with 7.7.0. Compile each module that uses the SDK again.

## 1. Acronyms in Names

In 8.0.0, an acronym of three or more letters in a generated name has one capital letter.

| Text in 7.7.0 | Text in 8.0.0 | Example |
| --- | --- | --- |
| `SSO` | `Sso` | `SSOTokenResponse` is now `SsoTokenResponse` |
| `SAML` | `Saml` | `ConnectionType.OktaSAML` is now `ConnectionType.OktaSaml` |
| `JWT` | `Jwt` | `JWTTemplateResponse` is now `JwtTemplateResponse` |
| `SCIM` | `Scim` | `DirectoryType.OktaSCIMV20` is now `DirectoryType.OktaScimV20` |
| `MFA` | `Mfa` | `AuthenticationMFAFailed` is now `AuthenticationMfaFailed` |
| `PKCE` | `Pkce` | `PKCENotSupportedOAuthErrorBody` is now `PkceNotSupportedOAuthErrorBody` |

Two enum constants change from `Ip` to `IP`: `RadarListType.IpAddress` is now `RadarListType.IPAddress`, and `ErrorBodyCode.IpAddressRequired` is now `ErrorBodyCode.IPAddressRequired`.

The rule changes 51 classes, 7 type aliases, 11 functions, 1 property and 118 enum constants. The appendix lists each one.

### Names that do not change

The SSO helpers that are not generated keep their names:

- `SSOAuthorizationUrlOptions`
- `SSOPKCEAuthorizationUrlResult`
- `SSOLogoutUrlOptions`
- `getAuthorizationUrlWithPKCE`
- `getProfileAndTokenWithPKCE`

The accessor `workos.sso` keeps its name. Its type is now `Sso`.

### Before

```kotlin
import com.workos.models.SSOTokenResponse
import com.workos.sso.SSO
import com.workos.types.ConnectionType
import com.workos.types.SSOProvider

val sso: SSO = workos.sso
val token: SSOTokenResponse = sso.getProfileAndToken(code = code)

val provider = SSOProvider.GoogleOAuth
val isOktaSaml = connection.connectionType == ConnectionType.OktaSAML

val certificates = workos.sso.listConnectionSAMLIdpSigningCerts(connectionId)
val template = workos.userManagement.listJWTTemplate()
```

### After

```kotlin
import com.workos.models.SsoTokenResponse
import com.workos.sso.Sso
import com.workos.types.ConnectionType
import com.workos.types.SsoProvider

val sso: Sso = workos.sso
val token: SsoTokenResponse = sso.getProfileAndToken(code = code)

val provider = SsoProvider.GoogleOAuth
val isOktaSaml = connection.connectionType == ConnectionType.OktaSaml

val certificates = workos.sso.listConnectionSamlIdpSigningCerts(connectionId)
val template = workos.userManagement.listJwtTemplate()
```

### Functions

Each function in this table also has a `Suspend` variant. The `Suspend` variant has the same change.

| Class | Function in 7.7.0 | Function in 8.0.0 |
| --- | --- | --- |
| `Sso` | `createConnectionSAMLIdpSigningCert` | `createConnectionSamlIdpSigningCert` |
| `Sso` | `createConnectionSAMLSpEncryptionCert` | `createConnectionSamlSpEncryptionCert` |
| `Sso` | `createConnectionSAMLSpSigningCert` | `createConnectionSamlSpSigningCert` |
| `Sso` | `deleteConnectionSAMLIdpSigningCert` | `deleteConnectionSamlIdpSigningCert` |
| `Sso` | `deleteConnectionSAMLSpEncryptionCert` | `deleteConnectionSamlSpEncryptionCert` |
| `Sso` | `deleteConnectionSAMLSpSigningCert` | `deleteConnectionSamlSpSigningCert` |
| `Sso` | `listConnectionSAMLIdpSigningCerts` | `listConnectionSamlIdpSigningCerts` |
| `Sso` | `listConnectionSAMLSpEncryptionCerts` | `listConnectionSamlSpEncryptionCerts` |
| `Sso` | `listConnectionSAMLSpSigningCert` | `listConnectionSamlSpSigningCert` |
| `UserManagement` | `listJWTTemplate` | `listJwtTemplate` |
| `UserManagement` | `updateJWTTemplate` | `updateJwtTemplate` |

### Property

The property `idpSSOUrl` of `CreateConnectionSamlOptions` and `PatchConnectionSamlOptions` is now `idpSsoUrl`.

## 2. Pipes Provider Functions

Version 7.7.0 has the accessor `workos.pipesProvider` and the class `PipesProvider`. Version 8.0.0 removes them. `workos.pipes` now has their two functions, with shorter names.

| Name in 7.7.0 | Name in 8.0.0 |
| --- | --- |
| `workos.pipesProvider.listOrganizationDataIntegrationConfigurations` | `workos.pipes.listDataIntegrationConfigurations` |
| `workos.pipesProvider.updateOrganizationDataIntegrationConfiguration` | `workos.pipes.updateDataIntegrationConfiguration` |
| `PipesProviderOwnership` | `PipesOwnership` |

The sequence of the parameters is also different. In 8.0.0, `ownership` comes directly after the identifiers, and `requestOptions` is the last parameter. Use named arguments for the optional parameters.

### Before

```kotlin
val configurations = workos.pipesProvider.listOrganizationDataIntegrationConfigurations(organizationId)
```

### After

```kotlin
val configurations = workos.pipes.listDataIntegrationConfigurations(organizationId)
```

## 3. Directory Sync Groups and Users

In 7.7.0, four functions of `DirectorySync` have a `directoryId` parameter. Version 8.0.0 moves those signatures to four new functions. The four old names now have no `directoryId` parameter, and they are deprecated.

| Call in 7.7.0 | Call in 8.0.0 |
| --- | --- |
| `listGroups(directoryId, ...)` | `listGroupsForDirectory(directoryId, ...)` |
| `getGroup(directoryId, groupId)` | `getGroupForDirectory(directoryId, groupId)` |
| `listUsers(directoryId, ...)` | `listUsersForDirectory(directoryId, ...)` |
| `getUser(directoryId, userId)` | `getUserForDirectory(directoryId, userId)` |

Each function also has a `Suspend` variant with the same change.

### A call that compiles but does a different thing

The compiler gives an error for an old call of `getGroup` or `getUser`. It gives no error for an old call of `listGroups` or `listUsers` that has the directory as a positional argument.

In 8.0.0, the first parameter of `listGroups` and `listUsers` is `before`. Thus the SDK sends your directory identifier as the `before` cursor.

| Call | Request in 7.7.0 | Request in 8.0.0 |
| --- | --- | --- |
| `workos.directorySync.listGroups("directory_123")` | `GET /directories/directory_123/groups` | `GET /directory_groups?before=directory_123` |

The compiler gives a deprecation warning for the call. Find each call of `listGroups` and `listUsers`, and change it to the `ForDirectory` function.

### Before

```kotlin
val group = workos.directorySync.getGroup(directoryId, groupId)
val groups = workos.directorySync.listGroups(directoryId)
```

### After

```kotlin
val group = workos.directorySync.getGroupForDirectory(directoryId, groupId)
val groups = workos.directorySync.listGroupsForDirectory(directoryId)
```

### The old function names

In 8.0.0, the four old names call the endpoints `/directory_groups` and `/directory_users`:

- `listGroups` and `listUsers` have a `directory` parameter that is a filter.
- `getGroup(id)` and `getUser(id)` have one identifier.
- `listUsers` and `getUser` return `DirectoryUserWithGroups` values. The functions of 7.7.0 return `DirectoryUser` values.

Each of these functions has the `@Deprecated` annotation. Use the `ForDirectory` functions in new code.

## 4. Properties and Parameters with a New Type

### Properties that can be `null`

| Property | Type in 7.7.0 | Type in 8.0.0 |
| --- | --- | --- |
| `WebhookEndpoint.secret` | `String` | `String?` |
| `ClaimViewResponse.userCode` | `String` | `String?` |
| `AuditLogEvent.occurredAt` | `OffsetDateTime` | `OffsetDateTime?` |

#### Before

```kotlin
val secret: String = endpoint.secret
```

#### After

```kotlin
val secret: String = endpoint.secret ?: ""
```

### The constructor of `AuditLogEvent`

`occurredAt` is now optional, and it comes after `context` in the constructor. A call with positional arguments does not compile. Use named arguments.

```kotlin
val event =
  AuditLogEvent(
    action = "user.signed_in",
    occurredAt = OffsetDateTime.now(),
    actor = actor,
    targets = targets,
    context = context
  )
```

### Permissions of an agent blueprint

| Declaration | Type in 7.7.0 | Type in 8.0.0 |
| --- | --- | --- |
| `permissions` parameter of `agents.createBlueprint` | `List<String>?` | `List<Any>?` |
| `permissions` parameter of `agents.updateBlueprint` | `PatchField<List<String>>` | `PatchField<List<Any>>` |
| `AgentBlueprintsCreateRequest.permissions` | `List<String>?` | `List<Any>?` |
| `AgentBlueprintsUpdateRequest.permissions` | `List<String>?` | `List<Any>?` |

A `List<String>` argument continues to compile. Code that reads `permissions` gets `Any` items.

The two functions also have new parameters before `invocableAs`. Use named arguments for their optional parameters.

### Functions with a new return type

| Function | Return type in 7.7.0 | Return type in 8.0.0 |
| --- | --- | --- |
| `authorization.removeOrganizationRolePermission` | `Unit` | `Role` |
| `vault.deleteKv` | `Unit` | `DeleteObjectResponse` |

A call that does not use the result compiles without a change.

## 5. Model Classes That Are Now Type Aliases

Four model classes had the same properties as a different model. In 8.0.0, each one is a type alias of that model.

| Name | Class in 8.0.0 |
| --- | --- |
| `AuditLogEventCreateResponse` | `UpdateVaultKeyResponse` |
| `ErrorBodyWithCode` | `ApplicationTokenExchangeFailedDataError` |
| `PatchGroupRoleAssignments` | `PatchRoleAssignments` |
| `AuthenticationRadarRiskDetectedDataAction` | `RadarDetectionAction` |

Kotlin source that uses the old names continues to compile. Java source cannot use a Kotlin type alias, thus Java code must use the class names of 8.0.0.

## 6. Session Verification

No public name, parameter or return type of the session functions changes. These results change:

- Version 7.7.0 accepts only `RS256` tokens. Version 8.0.0 accepts each algorithm that the JWKS key of the token can verify, for example `ES256`.
- A token with no `exp` claim, or with an `exp` claim of `null`, now gives `Failure(INVALID_JWT)`. Version 7.7.0 gives `Success`.
- The SDK ignores a JWKS entry that it cannot read. In 7.7.0, one such entry makes each token fail.

No code change is necessary for these changes.

## 7. Idempotency Keys and Request Timeouts

No code change is necessary for these two corrections. The results of some calls change.

- The SDK now makes a random idempotency key for each `POST` call. In 7.7.0, two calls with the same payload get the same key.
- A per-request timeout is now a limit for the full call, with its retries. In 7.7.0, a retry can start after the timeout.

## 8. Items That Do Not Change

- The Maven coordinates are `com.workos:workos`.
- The constructor of `WorkOS` does not change for a client with an API key. Workload identity is new and optional.
- JSON property names and the wire values of enum constants do not change.

## Appendix: Each New Name

### Classes and type aliases

| Name in 7.7.0 | Name in 8.0.0 |
| --- | --- |
| `AuthenticationMFAFailed` | `AuthenticationMfaFailed` |
| `AuthenticationMFAFailedData` | `AuthenticationMfaFailedData` |
| `AuthenticationMFAFailedDataError` | `AuthenticationMfaFailedDataError` |
| `AuthenticationMFASucceeded` | `AuthenticationMfaSucceeded` |
| `AuthenticationMFASucceededData` | `AuthenticationMfaSucceededData` |
| `AuthenticationSSOFailed` | `AuthenticationSsoFailed` |
| `AuthenticationSSOFailedData` | `AuthenticationSsoFailedData` |
| `AuthenticationSSOFailedDataError` | `AuthenticationSsoFailedDataError` |
| `AuthenticationSSOFailedDataSSO` | `AuthenticationSsoFailedDataSso` |
| `AuthenticationSSOStarted` | `AuthenticationSsoStarted` |
| `AuthenticationSSOStartedData` | `AuthenticationSsoStartedData` |
| `AuthenticationSSOStartedDataSSO` | `AuthenticationSsoStartedDataSso` |
| `AuthenticationSSOSucceeded` | `AuthenticationSsoSucceeded` |
| `AuthenticationSSOSucceededData` | `AuthenticationSsoSucceededData` |
| `AuthenticationSSOSucceededDataSSO` | `AuthenticationSsoSucceededDataSso` |
| `AuthenticationSSOTimedOut` | `AuthenticationSsoTimedOut` |
| `AuthenticationSSOTimedOutData` | `AuthenticationSsoTimedOutData` |
| `AuthenticationSSOTimedOutDataError` | `AuthenticationSsoTimedOutDataError` |
| `AuthenticationSSOTimedOutDataSSO` | `AuthenticationSsoTimedOutDataSso` |
| `ConnectionSAMLCertificateRenewalRequired` | `ConnectionSamlCertificateRenewalRequired` |
| `ConnectionSAMLCertificateRenewalRequiredData` | `ConnectionSamlCertificateRenewalRequiredData` |
| `ConnectionSAMLCertificateRenewalRequiredDataCertificate` | `ConnectionSamlCertificateRenewalRequiredDataCertificate` |
| `ConnectionSAMLCertificateRenewalRequiredDataCertificateCertificateType` | `ConnectionSamlCertificateRenewalRequiredDataCertificateCertificateType` |
| `ConnectionSAMLCertificateRenewalRequiredDataConnection` | `ConnectionSamlCertificateRenewalRequiredDataConnection` |
| `ConnectionSAMLCertificateRenewed` | `ConnectionSamlCertificateRenewed` |
| `ConnectionSAMLCertificateRenewedData` | `ConnectionSamlCertificateRenewedData` |
| `ConnectionSAMLCertificateRenewedDataCertificate` | `ConnectionSamlCertificateRenewedDataCertificate` |
| `ConnectionSAMLCertificateRenewedDataCertificateCertificateType` | `ConnectionSamlCertificateRenewedDataCertificateCertificateType` |
| `ConnectionSAMLCertificateRenewedDataConnection` | `ConnectionSamlCertificateRenewedDataConnection` |
| `CreateConnectionSAMLOptions` | `CreateConnectionSamlOptions` |
| `CreateProtocolOptions.SAML` | `CreateProtocolOptions.Saml` |
| `CreateSAMLIdpSigningCertificate` | `CreateSamlIdpSigningCertificate` |
| `InvalidIdpSSOUrlErrorBody` | `InvalidIdpSsoUrlErrorBody` |
| `JWTTemplateResponse` | `JwtTemplateResponse` |
| `MFAChallengeErrorBody` | `MfaChallengeErrorBody` |
| `MFAEnrollmentErrorBody` | `MfaEnrollmentErrorBody` |
| `MFAEnrollmentOAuthErrorBody` | `MfaEnrollmentOAuthErrorBody` |
| `MFATotpSessionAuthenticateRequest` | `MfaTotpSessionAuthenticateRequest` |
| `MustUseSSOForSelectedOrganizationMessageErrorBody` | `MustUseSsoForSelectedOrganizationMessageErrorBody` |
| `PKCENotSupportedOAuthErrorBody` | `PkceNotSupportedOAuthErrorBody` |
| `PatchConnectionSAMLOptions` | `PatchConnectionSamlOptions` |
| `PatchProtocolOptions.SAML` | `PatchProtocolOptions.Saml` |
| `SAMLIdpSigningCertificate` | `SamlIdpSigningCertificate` |
| `SAMLIdpSigningCertificateList` | `SamlIdpSigningCertificateList` |
| `SAMLSpEncryptionCertificate` | `SamlSpEncryptionCertificate` |
| `SAMLSpEncryptionCertificateList` | `SamlSpEncryptionCertificateList` |
| `SAMLSpSigningCertificate` | `SamlSpSigningCertificate` |
| `SSO` | `Sso` |
| `SSOAuthorizeUrlResponse` | `SsoAuthorizeUrlResponse` |
| `SSODeviceAuthorizationRequest` | `SsoDeviceAuthorizationRequest` |
| `SSOGrantType` | `SsoGrantType` |
| `SSOLogoutAuthorizeRequest` | `SsoLogoutAuthorizeRequest` |
| `SSOLogoutAuthorizeResponse` | `SsoLogoutAuthorizeResponse` |
| `SSOProvider` | `SsoProvider` |
| `SSORequiredOAuthErrorBodyWithConnectionIdsListEmail` | `SsoRequiredOAuthErrorBodyWithConnectionIdsListEmail` |
| `SSOTokenResponse` | `SsoTokenResponse` |
| `SSOTokenResponseOAuthToken` | `SsoTokenResponseOAuthToken` |
| `UpdateJWTTemplate` | `UpdateJwtTemplate` |

### Enum constants

**`ConnectionDeletedDataConnectionType`, `ConnectionType`, `ConnectionsConnectionType`**

| Constant in 7.7.0 | Constant in 8.0.0 |
| --- | --- |
| `Auth0SAML` | `Auth0Saml` |
| `AzureSAML` | `AzureSaml` |
| `CasSAML` | `CasSaml` |
| `ClassLinkSAML` | `ClassLinkSaml` |
| `CloudflareSAML` | `CloudflareSaml` |
| `CyberArkSAML` | `CyberArkSaml` |
| `DuoSAML` | `DuoSaml` |
| `GenericSAML` | `GenericSaml` |
| `GoogleSAML` | `GoogleSaml` |
| `JumpCloudSAML` | `JumpCloudSaml` |
| `KeycloakSAML` | `KeycloakSaml` |
| `LastPassSAML` | `LastPassSaml` |
| `MiniOrangeSAML` | `MiniOrangeSaml` |
| `NetIqSAML` | `NetIqSaml` |
| `OktaSAML` | `OktaSaml` |
| `OneLoginSAML` | `OneLoginSaml` |
| `OracleSAML` | `OracleSaml` |
| `PingFederateSAML` | `PingFederateSaml` |
| `PingOneSAML` | `PingOneSaml` |
| `RipplingSAML` | `RipplingSaml` |
| `SalesforceSAML` | `SalesforceSaml` |
| `ShibbolethGenericSAML` | `ShibbolethGenericSaml` |
| `ShibbolethSAML` | `ShibbolethSaml` |
| `SimpleSAMLPhpSAML` | `SimpleSamlPhpSaml` |
| `VMwareSAML` | `VMwareSaml` |

**`DirectoryType`, `DsyncDeletedDataType`**

| Constant in 7.7.0 | Constant in 8.0.0 |
| --- | --- |
| `AzureSCIMV20` | `AzureScimV20` |
| `CyberarkSCIMV20` | `CyberarkScimV20` |
| `GenericSCIMV20` | `GenericScimV20` |
| `JumpCloudSCIMV20` | `JumpCloudScimV20` |
| `OktaSCIMV20` | `OktaScimV20` |
| `OneloginSCIMV20` | `OneloginScimV20` |
| `PingfederateSCIMV20` | `PingfederateScimV20` |
| `RipplingSCIMV20` | `RipplingScimV20` |
| `SailpointSCIMV20` | `SailpointScimV20` |

**`ErrorBodyCode`**

| Constant in 7.7.0 | Constant in 8.0.0 |
| --- | --- |
| `AmbiguousSAMLOptions` | `AmbiguousSamlOptions` |
| `BothSAMLAndOidcOptionsProvided` | `BothSamlAndOidcOptionsProvided` |
| `ConnectionIsNotSAML` | `ConnectionIsNotSaml` |
| `IncompleteSAMLOptions` | `IncompleteSamlOptions` |
| `InvalidIdpSSOUrl` | `InvalidIdpSsoUrl` |
| `IpAddressRequired` | `IPAddressRequired` |
| `MFAChallenge` | `MfaChallenge` |
| `MFAEnrollment` | `MfaEnrollment` |
| `SAMLOptionsRequired` | `SamlOptionsRequired` |

**`CreateWebhookEndpointEvents`**

| Constant in 7.7.0 | Constant in 8.0.0 |
| --- | --- |
| `AuthenticationMFASucceeded` | `AuthenticationMfaSucceeded` |
| `AuthenticationSSOFailed` | `AuthenticationSsoFailed` |
| `AuthenticationSSOStarted` | `AuthenticationSsoStarted` |
| `AuthenticationSSOSucceeded` | `AuthenticationSsoSucceeded` |
| `AuthenticationSSOTimedOut` | `AuthenticationSsoTimedOut` |
| `ConnectionSAMLCertificateRenewalRequired` | `ConnectionSamlCertificateRenewalRequired` |
| `ConnectionSAMLCertificateRenewed` | `ConnectionSamlCertificateRenewed` |

**`AuthenticateResponseAuthenticationMethod`, `GenerateLinkIntent`, `InviteItContactIntents`, `RadarStandaloneAssessRequestAuthMethod`, `UserSessionsAuthMethod`**

| Constant in 7.7.0 | Constant in 8.0.0 |
| --- | --- |
| `SSO` | `Sso` |

**`PatchConnectionOidcOptionsTokenAuthenticationMethod`**

| Constant in 7.7.0 | Constant in 8.0.0 |
| --- | --- |
| `PrivateKeyJWT` | `PrivateKeyJwt` |

**`RadarListType`**

| Constant in 7.7.0 | Constant in 8.0.0 |
| --- | --- |
| `IpAddress` | `IPAddress` |

**`ResourceExportFailedDataResourceType`**

| Constant in 7.7.0 | Constant in 8.0.0 |
| --- | --- |
| `SCIMLogs` | `ScimLogs` |

**`WidgetSessionTokenScopes`**

| Constant in 7.7.0 | Constant in 8.0.0 |
| --- | --- |
| `WidgetsSSOManage` | `WidgetsSsoManage` |
