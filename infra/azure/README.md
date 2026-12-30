# Azure infrastructure (VM target)

Terraform for running brightwater-billing on Azure virtual machines, replacing BW-WEB-01/02 and BW-DB-01:

| Resource | Replaces | Notes |
|---|---|---|
| Application Gateway WAF_v2 (`gateway.tf`) | the load balancer | Public HTTPS on 443, certificate from Key Vault, health probe `/actuator/health` |
| `vm_count` Ubuntu 24.04 VMs (`vm.tf`, `cloud-init.yaml.tftpl`) | BW-WEB-01, BW-WEB-02 | Spread over zones, no public IP, Java 21, systemd unit |
| Azure Database for MySQL Flexible Server 8.0 (`mysql.tf`) | BW-DB-01 | Private VNet access only, TLS required, zone-redundant HA, 14 days of backups |
| Key Vault (`keyvault.tf`) | `/etc/brightwater/billing.env` secrets | VMs read secrets with their managed identity at start-up |
| NAT gateway (`network.tf`) | | Outbound access for packages and the payment provider |

## Deploy

1. Put the TLS certificate (PFX) in a Key Vault and copy `terraform.tfvars.example` to `terraform.tfvars`.
2. Configure a remote state backend in `versions.tf` (the state holds the generated database passwords).
3. `terraform init && terraform plan -out tfplan && terraform apply tfplan`
4. Add the secrets that Terraform does not manage:

   ```
   az keyvault secret set --vault-name <key_vault_name> --name payments-api-key --value <key>
   az keyvault secret set --vault-name <key_vault_name> --name payments-callback-secret --value <secret>
   ```

5. Create the application database user once, as the admin (password in the `db-admin-password` secret):

   ```sql
   CREATE USER 'billing_app'@'%' IDENTIFIED BY '<db-password secret>' REQUIRE SSL;
   GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES, DROP ON billing.* TO 'billing_app'@'%';
   ```

   (CREATE/ALTER/INDEX/REFERENCES/DROP are for the Flyway migrations the application runs at start-up.)
6. Copy the jar: `HOSTS="<vm_private_ips>" deploy/release.sh` from a machine inside the VNet (Bastion, VPN or a
   self-hosted build agent).

## Data migration

Dump BW-DB-01 (`mysqldump --single-transaction billing`) and load it into the flexible server before the first start.
The application baselines an existing schema at migration version 2 and then applies V3 (unique invoice per customer
and month, wider password column, ShedLock table).

## Notes

- The JDBC URL uses `sslMode=VERIFY_IDENTITY`; the server certificate chains to DigiCert Global Root G2 / Microsoft
  RSA Root CA 2017, which must be in the JVM trust store (add them to cacerts if your JDK lacks them).
- Invoice run summaries are written to `/var/brightwater/invoices` on the VM that ran the job (only one does, thanks
  to the database lock). Mount an Azure Files share there if they must be shared.
