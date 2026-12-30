#!/bin/sh
# Release: copies the jar the pipeline built to both servers and restarts them one after the other.
# Sample values: the hosts and the account are invented.
set -e

for host in bw-web-01 bw-web-02; do
  scp billing-web/target/billing-web-5.2.0.jar deploy@"$host":/opt/brightwater/
  ssh deploy@"$host" "sudo systemctl restart brightwater-billing"
  sleep 20
done
