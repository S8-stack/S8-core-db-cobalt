package com.s8.core.db.cobalt.store;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.s8.api.flow.S8User;
import com.s8.api.flow.space.AccessSpaceS8Request;
import com.s8.api.flow.space.AccessSpaceS8Response;
import com.s8.api.flow.space.CreateSpaceS8Request;
import com.s8.api.flow.space.CreateSpaceS8Response;
import com.s8.api.flow.space.ExposeSpaceS8Request;
import com.s8.api.flow.space.ExposeSpaceS8Response;
import com.s8.base.io.json.JSON_Lexicon;
import com.s8.base.io.json.types.JSON_CompilingException;
import com.s8.base.io.json.utilities.JOOS_BufferedFileWriter;
import com.s8.bohr.io.lithium.codebase.LiCodebase;
import com.s8.core.arch.silicon.SiEventListener;
import com.s8.core.arch.silicon.SiliconEngine;
import com.s8.core.arch.titanium.handlers.h3.H3MgHandler;
import com.s8.core.arch.titanium.handlers.h3.H3MgIOModule;


/**
 * 
 * @author pc
 *
 */
public class SpaceMgDatabase extends H3MgHandler<SpaceMgStore> {

	
	public final static String METADATA_FILENAME = "store-meta.js";
	
	
	public final LiCodebase codebase;
	
	public final Path rootFolderPath;
	
	public final IOModule ioModule;
	
	/**
	 * 
	 * @param ng
	 * @param codebase
	 * @param storeInfoPathname
	 * @param initializer
	 * @throws JSON_CompilingException
	 */
	public SpaceMgDatabase(SiliconEngine ng, 
			LiCodebase codebase, 
			Path rootFolderPath, boolean isSaved) throws JSON_CompilingException {
		super(ng, isSaved);
		this.codebase = codebase;
		this.rootFolderPath = rootFolderPath;
		this.ioModule = new IOModule(this);
	}
	

	@Override
	public String getName() {
		return "store";
	}

	@Override
	public H3MgIOModule<SpaceMgStore> getIOModule() {
		return ioModule;
	}

	@Override
	public List<H3MgHandler<?>> getSubHandlers() {
		SpaceMgStore store = getResource();
		if(store != null) { 
			return store.getSpaceHandlers(); 
		}
		else {
			return new ArrayList<>();
		}
	}

	
	public Path getFolderPath() {
		return rootFolderPath;
	}
	
	
	public Path getMetadataFilePath() {
		return rootFolderPath.resolve(METADATA_FILENAME);
	}
	
	public static Path getMetadataFilePath(Path rootFolderPath) {
		return rootFolderPath.resolve(METADATA_FILENAME);
	}

	
	

	/**
	 * 
	 * @param t
	 * @param spaceId
	 * @param onProceed
	 * @param onFailed
	 */
	public void createSpace(long t, S8User initiator, CreateSpaceS8Request request, 
			CompletableFuture<CreateSpaceS8Response> future) {
		pushOpLast(new CreateSpaceOp(t, initiator, this, request, future));
	}
	
	
	
	/**
	 * 
	 * @param t
	 * @param spaceId
	 * @param onProceed
	 * @param onFailed
	 */
	public void accessSpace(long t, S8User initiator, AccessSpaceS8Request request, 
			CompletableFuture<AccessSpaceS8Response> future) {
		pushOpLast(new AccessSpaceOp(t, initiator, this, request, future));
	}

	

	/**
	 * 
	 * @param t
	 * @param spaceId
	 * @param onProceed
	 * @param onFailed
	 */
	public void exposeObjects(long t, S8User initiator, ExposeSpaceS8Request request,
			CompletableFuture<ExposeSpaceS8Response> future) {
		pushOpLast(new ExposeObjectsOp(t, initiator, this, request, future));
	}

	
	
	public static void init(String rootFolderPathname) throws IOException, JSON_CompilingException {
		
		SpaceMgStoreMetadata metadata = new SpaceMgStoreMetadata();
		metadata.rootFolderPathname = rootFolderPathname;
		
		Path rootFolderPath = Path.of(rootFolderPathname);
		Path metadataFilePath = rootFolderPath.resolve(METADATA_FILENAME);
		
		Files.createDirectories(rootFolderPath);
		FileChannel channel = FileChannel.open(metadataFilePath, StandardOpenOption.WRITE, StandardOpenOption.CREATE);
		JSON_Lexicon lexicon = JSON_Lexicon.from(SpaceMgStoreMetadata.class);
		JOOS_BufferedFileWriter writer = new JOOS_BufferedFileWriter(channel, StandardCharsets.UTF_8, 256);
		
		lexicon.compose(writer, metadata, "   ", false);
		writer.close();
	}
	
	
	/**
	 * Stop all new operations, save assets and trigger onStopped
	 * @param listener
	 */
	public void stop(SiEventListener listener) {
		unmount(getLastOpTimestamp(), isDetachable -> listener.onHappened());
	}
	
}
