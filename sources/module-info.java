/**
 * 
 */

import com.s8.api.meta.S8ModuleDescriptor;
import com.s8.core.db.cobalt.S8CoreDbCobalt;


@S8ModuleDescriptor(def = S8CoreDbCobalt.class)
module com.s8.core.db.cobalt {
	
	exports com.s8.core.db.cobalt;
	exports com.s8.core.db.cobalt.entry;
	exports com.s8.core.db.cobalt.store;
	

	requires transitive com.s8.api;
	requires transitive com.s8.base.io.xml;
	
	requires transitive com.s8.bohr.io.lithium;
	requires transitive com.s8.core.arch.titanium;
	
}