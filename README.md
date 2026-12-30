

# source 

./eclipse -nosplash -application org.eclipse.equinox.p2.director \
  -repository https://download.eclipse.org/releases/2026-12/ \
  -installIU \
org.eclipse.core.runtime.source,\
org.eclipse.core.resources.source,\
org.eclipse.debug.core.source,\
org.eclipse.jdt.core.source,\
org.eclipse.jdt.launching.source,\
org.eclipse.jdt.junit.core.source,\
org.eclipse.osgi.source
  