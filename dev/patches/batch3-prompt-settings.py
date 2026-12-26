import sys,re,os,shutil; sys.path.insert(0,'/home/claude/work')
import jedit as J
R='/home/claude/work/clean/src/main/'; JV=R+'java/'; A=JV+'faber/agent/'; RS=R+'resources/faber/agent/'
def rd(p): return open(p,encoding='utf-8').read()
def wr(p,t): open(p,'w',encoding='utf-8').write(t)
# ---- AgentArchitecture
p=A+'AgentArchitecture.java'; t=rd(p)
s=t.index("\t/** An architecture with a client of its own (a scripted one in tests)"); e=t.index("\tpublic LlmProfile profile() { return profile; }"); e=t.index('\n',e)+1
t=t[:s]+'''	/** An architecture with a model client (a scripted one in tests) and the settings of its calls. */
	public AgentArchitecture(Agent agent, EventQueue eventQueue, LlmClient llmClient, ModelSettings settings, SeedGoal seedGoal) {
		this.eventQueue = eventQueue;
		this.agent = agent;
		this.llm = llmClient;
		this.settings = settings;
		this.seedGoal = seedGoal;
	}

	public ModelSettings settings() { return settings; }
'''+t[e:]
t=re.sub(r'\t/\*\* How this agent talks to its model:[^\n]*\n\tprivate final LlmProfile profile;\n\tprivate final String systemPrompt;\n','\t/** How this agent talks to its model. */\n\tprivate final ModelSettings settings;\n',t); assert 'LlmProfile profile' not in t
t=J.replace_once(t,'llm.plan(systemPrompt, attemptContext)','llm.plan(SystemPrompt.TEXT, attemptContext)','plan')
t=J.replace_once(t,'profile.formatAttempts','settings.formatAttempts','attempts')
t=J.replace_n(t,'SystemPrompt.standardTypesFor(profile.prompt)','SystemPrompt.STANDARD_TYPES',2,'types')
t=J.replace_once(t,'if (ObservedViewMode.focusOnce() && workspace.instanceOf(artifactId) != null','if (workspace.instanceOf(artifactId) != null','focus')
i=t.index('\t\tif (!ObservedViewMode.idsFirst()) {'); j=J._scan(t,i); j=t.index('\n',j)+1
t=t[:i]+t[j:]
assert 'ObservedViewMode' not in t, [l for l in t.split('\n') if 'ObservedViewMode' in l]
wr(p,t)
# ---- Agent
p=A+'Agent.java'; t=rd(p)
s=t.index('\tpublic Agent(String agentId, SeedGoal seedGoal) {'); e=t.index('\tpublic String getAgentId()')
t=t[:s]+'''	/** An agent whose model client is built from the settings. */
	public Agent(String agentId, ModelSettings settings, SeedGoal seedGoal) {
		this(agentId, settings.newClient(), settings, seedGoal);
	}

	/** An agent with a model client of its own (a scripted one, in tests). */
	public Agent(String agentId, LlmClient client, ModelSettings settings, SeedGoal seedGoal) {
		this();
		this.agentId = agentId;
		agentArch = new AgentArchitecture(this, eventQueue, client, settings, seedGoal);
	}

	public ModelSettings modelSettings() { return agentArch.settings(); }
	public String llmModelId() { return agentArch.llmClient().modelId(); }

'''+t[e:]
wr(p,t)
# ---- the scenarios side: ProfileParser reduced to what the consolidated line uses; RequestClauses goes
wr(JV+'scenarios/ProfileParser.java','''package scenarios;

import faber.agent.ModelSettings;
import faber.agent.SystemPrompt;

/** The arguments every scenario takes besides its own: the model, and when a run ends. */
public final class ProfileParser {
	private ProfileParser() {}

	public static final String USAGE = "[--model=ID] [--max-seconds=N] [--quiet-stop=off] [--quiet-cycles=N] [--quiet-seconds=N]";

	public static ModelSettings fetchProfile(String[] args) {
		String model = null;
		for (String a : args) {
			if (a.startsWith("--model=")) { model = a.substring("--model=".length()).trim(); if (model.isEmpty()) throw new IllegalArgumentException("--model takes the id of a model (e.g. claude-haiku-5-5)"); }
			else if (a.startsWith("--max-seconds=") || a.startsWith("--quiet-stop=") || a.startsWith("--quiet-cycles=") || a.startsWith("--quiet-seconds=")) continue;     // read by ScenarioDriver.quietStop
			else throw new IllegalArgumentException("a scenario does not take '" + a + "'; its arguments are " + USAGE + ", all optional");
		}
		return model == null ? ModelSettings.DEFAULT : ModelSettings.DEFAULT.withModel(model);
	}

	/** The launcher's lines at the head of a run's log. */
	public static void announce(ModelSettings settings) {
		System.out.println("[faber] model: " + settings.modelId + " (" + settings.describe() + "); system prompt: " + SystemPrompt.fingerprint());
	}
}
''')
os.remove(JV+'scenarios/RequestClauses.java')
p=JV+'scenarios/MissionInboxMain.java'; t=rd(p); t=t.replace('faber.agent.LlmProfile profile','faber.agent.ModelSettings profile'); wr(p,t)
print("batch 3 applied")
