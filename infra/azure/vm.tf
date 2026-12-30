# The application servers (replace BW-WEB-01 and BW-WEB-02), spread over availability zones, no public IP.

resource "azurerm_network_interface" "app" {
  count               = var.vm_count
  name                = "nic-${var.prefix}-app-${count.index + 1}"
  location            = azurerm_resource_group.main.location
  resource_group_name = azurerm_resource_group.main.name
  tags                = var.tags

  ip_configuration {
    name                          = "internal"
    subnet_id                     = azurerm_subnet.app.id
    private_ip_address_allocation = "Dynamic"
  }
}

resource "azurerm_network_interface_application_gateway_backend_address_pool_association" "app" {
  count                   = var.vm_count
  network_interface_id    = azurerm_network_interface.app[count.index].id
  ip_configuration_name   = "internal"
  backend_address_pool_id = one([for pool in azurerm_application_gateway.main.backend_address_pool : pool.id if pool.name == local.backend_pool])
}

resource "azurerm_linux_virtual_machine" "app" {
  count                           = var.vm_count
  name                            = "vm-${var.prefix}-app-${count.index + 1}"
  location                        = azurerm_resource_group.main.location
  resource_group_name             = azurerm_resource_group.main.name
  size                            = var.vm_size
  zone                            = tostring(count.index % 3 + 1)
  admin_username                  = var.admin_username
  disable_password_authentication = true
  network_interface_ids           = [azurerm_network_interface.app[count.index].id]
  secure_boot_enabled             = true
  vtpm_enabled                    = true
  patch_mode                      = "AutomaticByPlatform"
  provision_vm_agent              = true
  tags                            = var.tags

  custom_data = base64encode(templatefile("${path.module}/cloud-init.yaml.tftpl", {
    key_vault_uri     = azurerm_key_vault.main.vault_uri
    db_host           = azurerm_mysql_flexible_server.main.fqdn
    db_name           = azurerm_mysql_flexible_database.billing.name
    db_username       = "billing_app"
    oidc_issuer_uri   = var.oidc_issuer_uri
    oidc_audience     = var.oidc_audience
    customer_id_claim = var.customer_id_claim
    payments_url      = var.payments_url
  }))

  admin_ssh_key {
    username   = var.admin_username
    public_key = var.admin_ssh_public_key
  }

  identity {
    type = "SystemAssigned"
  }

  os_disk {
    caching              = "ReadWrite"
    storage_account_type = "Premium_LRS"
  }

  source_image_reference {
    publisher = "Canonical"
    offer     = "ubuntu-24_04-lts"
    sku       = "server"
    version   = "latest"
  }

  boot_diagnostics {}
}
