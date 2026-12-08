package agentium;

import org.eclipse.ui.plugin.AbstractUIPlugin;
import org.osgi.framework.BundleContext;

import agentium.core.context.Context;

public class Activator extends AbstractUIPlugin {

	public static final String PLUGIN_ID = "Agentium"; //$NON-NLS-1$
	private static Activator plugin;

	public Activator() {
	}


	@Override
	public void start(BundleContext context) throws Exception {
		super.start(context);
		plugin = this;
		Context.getInstance().bind();
	}

	@Override
	public void stop(BundleContext context) throws Exception {
		plugin = null;
		super.stop(context);
	}

	public static Activator getDefault() {
		return plugin;
	}

}
