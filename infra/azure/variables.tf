variable "subscription_id" {
  description = "Azure subscription to deploy into."
  type        = string
}

variable "location" {
  description = "Azure region."
  type        = string
  default     = "westeurope"
}

variable "prefix" {
  description = "Short name used in resource names (lowercase letters and digits)."
  type        = string
  default     = "bwbilling"

  validation {
    condition     = can(regex("^[a-z0-9]{3,12}$", var.prefix))
    error_message = "Use 3 to 12 lowercase letters or digits."
  }
}

variable "tags" {
  type    = map(string)
  default = { application = "brightwater-billing" }
}

variable "vnet_address_space" {
  type    = string
  default = "10.20.0.0/16"
}

variable "vm_count" {
  description = "Number of application VMs (the old estate had two: BW-WEB-01 and BW-WEB-02)."
  type        = number
  default     = 2
}

variable "vm_size" {
  type    = string
  default = "Standard_D2s_v5"
}

variable "admin_username" {
  type    = string
  default = "azureuser"
}

variable "admin_ssh_public_key" {
  description = "SSH public key of the deploy account. The VMs have no public IP: reach them through Azure Bastion or a VPN."
  type        = string
}

variable "mysql_sku" {
  type    = string
  default = "GP_Standard_D2ds_v4"
}

variable "mysql_version" {
  type    = string
  default = "8.0.21"
}

variable "tls_certificate_secret_id" {
  description = "Versionless secret id of the TLS certificate (PFX) in Key Vault that the Application Gateway serves, e.g. https://<vault>.vault.azure.net/secrets/billing-tls"
  type        = string
}

variable "tls_certificate_key_vault_id" {
  description = "Resource id of the Key Vault that holds the TLS certificate (the gateway identity is given read access)."
  type        = string
}

variable "oidc_issuer_uri" {
  description = "OpenID Connect issuer of the access tokens, e.g. https://login.microsoftonline.com/<tenant-id>/v2.0"
  type        = string
}

variable "oidc_audience" {
  description = "Audience (application ID URI or client id) the access tokens must be issued for."
  type        = string
}

variable "customer_id_claim" {
  description = "Access token claim that holds the Brightwater customer id."
  type        = string
  default     = "customer_id"
}

variable "payments_url" {
  type    = string
  default = "https://pay.brightwater-payments.example"
}
