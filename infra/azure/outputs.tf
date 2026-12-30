output "public_ip" {
  description = "Public IP of the Application Gateway: point the billing DNS name at it."
  value       = azurerm_public_ip.gateway.ip_address
}

output "vm_private_ips" {
  description = "Private IPs of the application VMs, for deploy/release.sh (HOSTS)."
  value       = azurerm_network_interface.app[*].private_ip_address
}

output "mysql_fqdn" {
  value = azurerm_mysql_flexible_server.main.fqdn
}

output "key_vault_name" {
  value = azurerm_key_vault.main.name
}
