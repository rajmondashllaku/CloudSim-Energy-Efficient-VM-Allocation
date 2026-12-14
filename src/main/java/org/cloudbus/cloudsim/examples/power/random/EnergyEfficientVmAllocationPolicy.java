package org.cloudbus.cloudsim.examples.power.random;

import java.util.List;
import java.util.Set;

import org.cloudbus.cloudsim.Host;
import org.cloudbus.cloudsim.Vm;
import org.cloudbus.cloudsim.power.PowerHost;
import org.cloudbus.cloudsim.power.PowerVmAllocationPolicyMigrationStaticThreshold;
import org.cloudbus.cloudsim.power.PowerVmSelectionPolicy;

/**
 * Energy-aware VM placement for the CloudSim 3.0.3 ThrRs workload.
 *
 * <p>Candidate hosts must have enough physical resources and keep provisioned CPU
 * utilization at or below the configured threshold. Among eligible hosts, the
 * policy minimizes the incremental power estimated by the host's CloudSim power
 * model. If power costs differ by no more than 0.5 W, it prefers the host with
 * the lower projected CPU utilization; host id is the final deterministic tie
 * breaker.</p>
 */
public class EnergyEfficientVmAllocationPolicy extends PowerVmAllocationPolicyMigrationStaticThreshold {

	private static final double POWER_TIE_TOLERANCE_WATTS = 0.5;

	private final double utilizationThreshold;
	private int initialAllocationFailures;

	public EnergyEfficientVmAllocationPolicy(
			List<? extends Host> hostList,
			PowerVmSelectionPolicy vmSelectionPolicy,
			double utilizationThreshold) {
		super(hostList, vmSelectionPolicy, utilizationThreshold);
		if (utilizationThreshold <= 0 || utilizationThreshold > 1) {
			throw new IllegalArgumentException("CPU threshold must be in the range (0, 1].");
		}
		this.utilizationThreshold = utilizationThreshold;
	}

	@Override
	public PowerHost findHostForVm(Vm vm, Set<? extends Host> excludedHosts) {
		PowerHost bestHost = null;
		double bestPowerIncrease = Double.MAX_VALUE;
		double bestProjectedUtilization = Double.MAX_VALUE;
		final double vmCpuDemand = estimatedCpuDemand(vm);

		for (PowerHost host : this.<PowerHost> getHostList()) {
			if (excludedHosts.contains(host) || !hasPhysicalCapacity(host, vm)) {
				continue;
			}

			double currentCpu = getEstimatedCpuMips(host);
			double projectedUtilization = (currentCpu + vmCpuDemand) / host.getTotalMips();
			if (projectedUtilization > utilizationThreshold) {
				continue;
			}

			try {
				double currentUtilization = Math.min(1.0, currentCpu / host.getTotalMips());
				double currentPower = host.getPowerModel().getPower(currentUtilization);
				double projectedPower = host.getPowerModel().getPower(projectedUtilization);
				double powerIncrease = projectedPower - currentPower;

				if (isBetterCandidate(
						powerIncrease,
						projectedUtilization,
						host,
						bestPowerIncrease,
						bestProjectedUtilization,
						bestHost)) {
					bestHost = host;
					bestPowerIncrease = powerIncrease;
					bestProjectedUtilization = projectedUtilization;
				}
			} catch (Exception ignored) {
				// A host whose power model cannot evaluate this operating point is not eligible.
			}
		}

		return bestHost;
	}

	@Override
	public boolean allocateHostForVm(Vm vm) {
		boolean allocated = super.allocateHostForVm(vm);
		if (!allocated) {
			initialAllocationFailures++;
		}
		return allocated;
	}

	public int getInitialAllocationFailures() {
		return initialAllocationFailures;
	}

	public double getUtilizationThreshold() {
		return utilizationThreshold;
	}

	private boolean hasPhysicalCapacity(PowerHost host, Vm vm) {
		return host.getNumberOfPes() >= vm.getNumberOfPes()
				&& host.getVmScheduler().getPeCapacity() >= vm.getMips()
				&& host.getStorage() >= vm.getSize()
				&& host.getRamProvisioner().getAvailableRam() >= vm.getRam()
				&& host.getBwProvisioner().getAvailableBw() >= vm.getBw()
				&& host.isSuitableForVm(vm);
	}

	private double getEstimatedCpuMips(PowerHost host) {
		double estimatedMips = 0;
		for (Vm allocatedVm : host.<Vm> getVmList()) {
			estimatedMips += estimatedCpuDemand(allocatedVm);
		}
		return estimatedMips;
	}

	private double estimatedCpuDemand(Vm vm) {
		// The random Cloudlet workload has an expected CPU utilization of 50%.
		return Math.max(vm.getCurrentRequestedTotalMips(), vm.getMips() * vm.getNumberOfPes() * 0.5);
	}

	private boolean isBetterCandidate(
			double powerIncrease,
			double projectedUtilization,
			PowerHost host,
			double bestPowerIncrease,
			double bestProjectedUtilization,
			PowerHost bestHost) {
		if (bestHost == null || powerIncrease < bestPowerIncrease - POWER_TIE_TOLERANCE_WATTS) {
			return true;
		}
		if (Math.abs(powerIncrease - bestPowerIncrease) <= POWER_TIE_TOLERANCE_WATTS) {
			if (projectedUtilization < bestProjectedUtilization - 1e-12) {
				return true;
			}
			return Math.abs(projectedUtilization - bestProjectedUtilization) <= 1e-12
					&& host.getId() < bestHost.getId();
		}
		return false;
	}
}
