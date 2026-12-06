package com.s8.core.db.cobalt.entry;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;

import com.s8.api.S8;
import com.s8.api.flow.S8TaskProfile;
import com.s8.api.flow.S8User;
import com.s8.api.flow.space.AccessSpaceS8Request;
import com.s8.api.flow.space.AccessSpaceS8Response;
import com.s8.api.flow.space.SpaceS8Options;
import com.s8.api.flow.space.SpaceS8Status;
import com.s8.api.flow.space.objects.SpaceS8Object;
import com.s8.api.log.S8LogEntryNature;
import com.s8.base.io.bytes.linked.LinkedByteInflow;
import com.s8.base.io.bytes.linked.LinkedByteOutflow;
import com.s8.bohr.io.lithium.branches.LiBranch;
import com.s8.bohr.io.lithium.branches.LiInbound;
import com.s8.bohr.io.lithium.branches.LiOutbound;
import com.s8.bohr.io.lithium.codebase.LiCodebase;
import com.s8.core.arch.silicon.async.MthProfile;
import com.s8.core.arch.titanium.databases.RequestDbMgOperation;
import com.s8.core.arch.titanium.handlers.h3.ConsumeResourceMgAsyncTask;
import com.s8.core.arch.titanium.handlers.h3.H3MgHandler;

/**
 * 
 * @author pierreconvert
 *
 */
class AccessSpaceOp extends RequestDbMgOperation<LiBranch> {





	public final MgSpaceHandler spaceHandler;



	/**
	 * 
	 */
	public final AccessSpaceS8Request request;



	public final CompletableFuture<AccessSpaceS8Response> future;


	/**
	 * 
	 * @param branchHandler
	 * @param onSucceed
	 * @param onFailed
	 */
	public AccessSpaceOp(long timestamp, S8User initiator, MgSpaceHandler spaceHandler, AccessSpaceS8Request request, 
			CompletableFuture<AccessSpaceS8Response> future) {
		super(timestamp, initiator);
		this.spaceHandler = spaceHandler;
		this.request = request;
		this.future = future;
	}


	@Override
	public ConsumeResourceMgAsyncTask<LiBranch> createAsyncTask() {

		MthProfile profile = translateProfile(request.taskProfile);

		return new ConsumeResourceMgAsyncTask<LiBranch>(spaceHandler) {


			@Override
			public MthProfile profile() { 
				return profile; 
			}

			@Override
			public String describe() {
				return "CLONE-HEAD on "+spaceHandler.getIdentifier()+" branch of "+handler.getName()+ " repository";
			}

			@Override
			public boolean consumeResource(LiBranch branch) {
				boolean hasBeenModified = false;

				try {
					SpaceS8Object[] objects = branch.getCurrentExposure();

					/* handle objects */
					request.handler.handle(objects);

					//long version = branch.getVersion();

					AccessSpaceS8Response response = new AccessSpaceS8Response(SpaceS8Status.OK, 0x00L);

					hasBeenModified = branch.getGraph().hasUnpublishedChanges();

					boolean writeChangesImmediatelyAfter = (request.options & SpaceS8Options.WRITE_CHANGES_IMMEDIATELY_AFTER) != 0x00;

					if(hasBeenModified && writeChangesImmediatelyAfter) {
						handler.save();
					}

					future.complete(response);
				}
				catch(Exception exception) {
					
					revert(branch);
					
					S8.LOG.record(S8LogEntryNature.EXCEPTION, getClass(), initiator, exception.getMessage(), S8.LOG.format(exception));
					exception.printStackTrace();
					future.complete(new AccessSpaceS8Response(SpaceS8Status.INTERNAL_ERROR, 0x00L));
				}

				return hasBeenModified;
			}


			@Override
			public void onExceptionOccured(Exception exception) {
				S8.LOG.record(S8LogEntryNature.ERROR, getClass(), initiator, exception.getMessage(), S8.LOG.format(exception));
				exception.printStackTrace();
				future.complete(new AccessSpaceS8Response(SpaceS8Status.INTERNAL_ERROR, 0x00L));
			}

		};
	}


	@Override
	public H3MgHandler<LiBranch> getHandler() {
		return spaceHandler;
	}



	public static MthProfile translateProfile(S8TaskProfile profile) {
		switch(profile) {
		case S8TaskProfile.FX0 : return MthProfile.FX0;
		case S8TaskProfile.FX1 : return MthProfile.FX1;
		case S8TaskProfile.FX2 : return MthProfile.FX2;
		case S8TaskProfile.FX3 : return MthProfile.FX3;
		case S8TaskProfile.FX4 : return MthProfile.FX4;
		case S8TaskProfile.FX5 : return MthProfile.FX5;
		case S8TaskProfile.FX6 : return MthProfile.FX6;
		case S8TaskProfile.FX7 : return MthProfile.FX7;
		default : return MthProfile.FX7;
		}
	}
	
	
	
	private void revert(LiBranch branch) {
		try {
			spaceHandler.revert(rebuild(branch));
		}
		catch(Exception exception) {
			S8.LOG.record(S8LogEntryNature.ERROR, getClass(), initiator, exception.getMessage(), S8.LOG.format(exception));
			exception.printStackTrace();
			/* nothing else to do */
		}
	}
	
	private LiBranch rebuild(LiBranch branch) throws IOException {
		LiCodebase codebase = spaceHandler.getStore().getCodebase();
		LinkedByteOutflow outflow = new LinkedByteOutflow();
		new LiOutbound(codebase).pushFrame(outflow, branch.pullDeltas());
		LiBranch fresh = new LiBranch(branch.id, codebase);
		new LiInbound(codebase).pullFrame(new LinkedByteInflow(outflow.getHead()), fresh);
		return fresh;
	}



}
