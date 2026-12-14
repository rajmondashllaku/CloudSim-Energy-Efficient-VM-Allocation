package org.cloudbus.cloudsim.examples.power.random;

import java.util.List;

import org.cloudbus.cloudsim.Cloudlet;
import org.cloudbus.cloudsim.HostStateHistoryEntry;
import org.cloudbus.cloudsim.Vm;
import org.cloudbus.cloudsim.VmAllocationPolicy;
import org.cloudbus.cloudsim.core.CloudSim;
import org.cloudbus.cloudsim.examples.power.Constants;
import org.cloudbus.cloudsim.examples.power.Helper;
import org.cloudbus.cloudsim.power.PowerDatacenter;
import org.cloudbus.cloudsim.power.PowerHost;
import org.cloudbus.cloudsim.power.PowerVmAllocationPolicyMigrationStaticThreshold;
import org.cloudbus.cloudsim.power.PowerVmSelectionPolicyRandomSelection;
import org.cloudbus.cloudsim.power.PowerHostUtilizationHistory;

/** Runs the unmodified THR+RS policy without verbose per-event logging. */
public class ThrRsBaselineQuiet extends RandomRunner {

	public ThrRsBaselineQuiet(double threshold) {
		super(false, false, "", "", "random", "thr", "rs", String.valueOf(threshold));
	}

	public static void main(String[] args) {
		double threshold = args.length > 0 ? Double.parseDouble(args[0]) : 0.8;
		new ThrRsBaselineQuiet(threshold);
	}

	@Override
	protected VmAllocationPolicy getVmAllocationPolicy(
			String vmAllocationPolicyName,
			String vmSelectionPolicyName,
			String parameterName) {
		return new CountingThrRsPolicy(
				hostList,
				new PowerVmSelectionPolicyRandomSelection(),
				Double.parseDouble(parameterName));
	}

	@Override
	protected void start(String experimentName, String outputFolder, VmAllocationPolicy vmAllocationPolicy) {
		try {
			PowerDatacenter datacenter = (PowerDatacenter) Helper.createDatacenter(
					"Datacenter", PowerDatacenter.class, hostList, vmAllocationPolicy);
			datacenter.setDisableMigrations(false);
			broker.submitVmList(vmList);
			broker.submitCloudletList(cloudletList);
			CloudSim.terminateSimulation(Constants.SIMULATION_LIMIT);
			double lastClock = CloudSim.startSimulation();
			List<Cloudlet> receivedCloudlets = broker.getCloudletReceivedList();
			CloudSim.stopSimulation();
			Helper.printResults(datacenter, vmList, lastClock, experimentName, Constants.OUTPUT_CSV, outputFolder);
			printAdditionalMetrics(receivedCloudlets, (CountingThrRsPolicy) vmAllocationPolicy);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	private void printAdditionalMetrics(List<Cloudlet> receivedCloudlets, CountingThrRsPolicy policy) {
		double utilizationSum = 0;
		double maximumUtilization = 0;
		long sampleCount = 0;
		double[] hostAverage = new double[hostList.size()];
		int hostsWithSamples = 0;
		for (int i = 0; i < hostList.size(); i++) {
			PowerHost host = hostList.get(i);
			List<HostStateHistoryEntry> history = ((PowerHostUtilizationHistory) host).getStateHistory();
			double hostUtilizationSum = 0;
			for (HostStateHistoryEntry entry : history) {
				double utilization = entry.getRequestedMips() / host.getTotalMips();
				utilizationSum += utilization;
				hostUtilizationSum += utilization;
				maximumUtilization = Math.max(maximumUtilization, utilization);
				sampleCount++;
			}
			if (!history.isEmpty()) {
				hostAverage[i] = hostUtilizationSum / history.size();
				hostsWithSamples++;
			}
		}
		double meanHostUtilization = 0;
		for (double utilization : hostAverage) {
			meanHostUtilization += utilization;
		}
		meanHostUtilization /= Math.max(1, hostsWithSamples);
		double variance = 0;
		for (double utilization : hostAverage) {
			double difference = utilization - meanHostUtilization;
			variance += difference * difference;
		}
		variance /= Math.max(1, hostsWithSamples);
		double coefficientOfVariation = meanHostUtilization == 0 ? 0 : Math.sqrt(variance) / meanHostUtilization;

		System.out.println("Additional metrics:");
		System.out.printf("Completed cloudlets: %d/%d%n", receivedCloudlets.size(), cloudletList.size());
		double completionTimeSum = 0;
		for (Cloudlet cloudlet : receivedCloudlets) {
			completionTimeSum += cloudlet.getFinishTime();
		}
		System.out.printf("Mean finished-cloudlet completion time: %.4f sec%n",
				receivedCloudlets.isEmpty() ? 0 : completionTimeSum / receivedCloudlets.size());
		System.out.printf("Initial VM allocation failures: %d%n", policy.getInitialAllocationFailures());
		System.out.printf("Mean requested CPU utilization: %.4f%%%n",
				sampleCount == 0 ? 0 : utilizationSum * 100 / sampleCount);
		System.out.printf("Peak requested CPU utilization: %.4f%%%n", maximumUtilization * 100);
		System.out.printf("Host mean-utilization coefficient of variation: %.6f%n", coefficientOfVariation);
	}

	/** Adds only a counter to the original THR+RS placement policy. */
	private static class CountingThrRsPolicy extends PowerVmAllocationPolicyMigrationStaticThreshold {
		private int initialAllocationFailures;

		CountingThrRsPolicy(
				List<? extends org.cloudbus.cloudsim.Host> hosts,
				PowerVmSelectionPolicyRandomSelection selectionPolicy,
				double threshold) {
			super(hosts, selectionPolicy, threshold);
		}

		@Override
		public boolean allocateHostForVm(Vm vm) {
			boolean allocated = super.allocateHostForVm(vm);
			if (!allocated) {
				initialAllocationFailures++;
			}
			return allocated;
		}

		int getInitialAllocationFailures() {
			return initialAllocationFailures;
		}
	}
}
