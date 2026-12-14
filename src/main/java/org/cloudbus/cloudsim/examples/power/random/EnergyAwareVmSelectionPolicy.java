package org.cloudbus.cloudsim.examples.power.random;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.cloudbus.cloudsim.Vm;
import org.cloudbus.cloudsim.core.CloudSim;
import org.cloudbus.cloudsim.examples.power.Constants;
import org.cloudbus.cloudsim.power.PowerHost;
import org.cloudbus.cloudsim.power.PowerVm;
import org.cloudbus.cloudsim.power.PowerVmSelectionPolicy;

/** Selects migrations by estimated energy savings per migration second. */
public class EnergyAwareVmSelectionPolicy extends PowerVmSelectionPolicy {

	private static final double MIGRATION_COOLDOWN = 2 * Constants.SCHEDULING_INTERVAL;
	private final Map<Integer, Double> lastSelectionTime = new HashMap<Integer, Double>();
	private final double utilizationThreshold;

	public EnergyAwareVmSelectionPolicy(double utilizationThreshold) {
		this.utilizationThreshold = utilizationThreshold;
	}

	@Override
	public Vm getVmToMigrate(PowerHost host) {
		List<PowerVm> migratableVms = getMigratableVms(host);
		if (migratableVms.isEmpty()) {
			return null;
		}

		double hostDemand = 0;
		for (PowerVm vm : host.<PowerVm> getVmList()) {
			hostDemand += estimatedCpuDemand(vm);
		}
		double excessMips = Math.max(0, hostDemand - utilizationThreshold * host.getTotalMips());

		PowerVm bestVm = null;
		double bestEnergyEfficiency = -1;
		double bestCpuReliefEfficiency = -1;
		double currentTime = CloudSim.clock();
		for (PowerVm vm : migratableVms) {
			Double lastSelected = lastSelectionTime.get(vm.getId());
			if (lastSelected != null && currentTime - lastSelected < MIGRATION_COOLDOWN) {
				continue;
			}
			double migrationSeconds = vm.getRam() / ((double) host.getBw() / (2 * 8000));
			double mipsRelieved = Math.min(estimatedCpuDemand(vm), excessMips);
			double transferTime = Math.max(migrationSeconds, 1e-9);
			double energySaved = estimatePowerSavedByRemoval(host, vm);
			if (energySaved <= 0) {
				continue;
			}
			double energyEfficiency = energySaved / transferTime;
			double cpuReliefEfficiency = mipsRelieved / transferTime;
			if (energyEfficiency > bestEnergyEfficiency + 1e-12
					|| (Math.abs(energyEfficiency - bestEnergyEfficiency) <= 1e-12
							&& (cpuReliefEfficiency > bestCpuReliefEfficiency + 1e-12
								|| (Math.abs(cpuReliefEfficiency - bestCpuReliefEfficiency) <= 1e-12
										&& (bestVm == null || vm.getId() < bestVm.getId()))))) {
				bestVm = vm;
				bestEnergyEfficiency = energyEfficiency;
				bestCpuReliefEfficiency = cpuReliefEfficiency;
			}
		}
		if (bestVm != null) {
			lastSelectionTime.put(bestVm.getId(), currentTime);
		}
		return bestVm;
	}

	private double estimatePowerSavedByRemoval(PowerHost host, PowerVm vm) {
		try {
			double currentUtilization = Math.min(1, host.getUtilizationOfCpu());
			double removedUtilization = estimatedCpuDemand(vm) / host.getTotalMips();
			double utilizationAfterRemoval = Math.max(0, currentUtilization - removedUtilization);
			return Math.max(0, host.getPowerModel().getPower(currentUtilization)
					- host.getPowerModel().getPower(utilizationAfterRemoval));
		} catch (Exception ignored) {
			return 0;
		}
	}

	private double estimatedCpuDemand(Vm vm) {
		return Math.max(vm.getCurrentRequestedTotalMips(), vm.getMips() * vm.getNumberOfPes() * 0.5);
	}
}
