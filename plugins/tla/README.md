# Integration to TLA+ (TLC and Apalache)

This folder contains plugins for the mapping of high-level Gamma (composite) models into [TLA+](https://lamport.azurewebsites.net/tla/tla.html) specifications through a symbolic transition systems formalism (xSTS). The plugins provide support for the seamless integration of Gamma and the [TLC](https://github.com/tlaplus/tlaplus) explicit-state model checker, that is, the construction of queries (temporal properties), their evaluation using TLC, and the back-annotation of the verification results in addition to the automated transformation of the Gamma models. The same TLA+ specifications can also be checked by the [Apalache](https://github.com/apalache-mc/apalache) symbolic (SMT-based) model checker.

## Setup

1. Set up an Eclipse with the [core Gamma plugins](../README.md).
2. Set up the [TLA+ tools](https://github.com/tlaplus/tlaplus):
   - Download the `tla2tools.jar` file (version 1.7.4 or higher) from [here](https://github.com/tlaplus/tlaplus/releases).
   - Create an environment variable named `TLA2TOOLS_JAR` that points to the downloaded jar file (absolute path, e.g., `C:\tools\tla2tools.jar`).
   - Make sure that `java` (Java 11 or higher) is on your `PATH` environment variable or default search path (depending on your OS).
3. Optionally, set up [Apalache](https://github.com/apalache-mc/apalache):
   - Download the `apalache-<version>.zip` file (version 0.63.0 or higher) from [here](https://github.com/apalache-mc/apalache/releases) and extract it.
   - Create an environment variable named `APALACHE_HOME` that points to the extracted folder, i.e., the folder that contains `lib/apalache.jar` (absolute path, e.g., `C:\tools\apalache-0.63.0`). Apalache bundles its SMT solver (Z3).
   - Apalache requires Java 21 or higher on your `PATH`.
4. Set up the plugins in this folder.
   - Import all Eclipse projects from this `tla` folder.

## Usage

Use `TLA` (or `TLA+` or `TLC`) as the analysis language in the `analysis` and `verification` tasks of the Gamma Genmodel Language, e.g.,

```
analysis {
	component : Crossroad
	language : TLA
	file : "Crossroad_TLA"
}

verification {
	language : TLA
	file : "Crossroad_TLA.tla"
	property-file : "Crossroad.gpd"
}
```

To check the same specification with Apalache, use `Apalache` as the language of the `verification` task (the `analysis` task can use either `TLA` or `Apalache`, as they generate the same file), e.g.,

```
verification {
	language : Apalache
	file : "Crossroad_TLA.tla"
	property-file : "Crossroad.gpd"
	verification-argument : "--length=20"
}
```

Note that TLC requires the module name of a TLA+ specification to match its file name; thus, Gamma replaces the characters that are not allowed in TLA+ identifiers (e.g., `-`) with `_` in the module name. It is advised to use file names that are valid TLA+ identifiers to be able to open the generated specifications in the TLA+ Toolbox directly.

The default argument of TLC is `-workers auto` (breadth-first search using all available cores, resulting in shortest counterexamples). Other TLC arguments, e.g., `-dfid 10` or `-depth 100`, can be specified using the `verification-argument` keyword of the `verification` task.

Apalache performs bounded model checking: it explores the executions up to a given number of steps (default argument: `--length=10`). If it finds a violation (or a witness), the result is definite and the trace is back-annotated; otherwise, the result is undefined, unless every execution of the model is shorter than the bound (then the whole state space has been explored). Other Apalache arguments, e.g., `--smt-encoding=arrays`, can also be specified using the `verification-argument` keyword.

## Mapping

- Every XSTS variable is mapped to a TLA+ variable; enumeration literals are mapped to strings and arrays are mapped to tuples.
- An XSTS step (in-event, out-event and merged transition actions) is mapped to a single TLA+ step (`Next`), i.e., every TLA+ state corresponds to a stable state of the model. The actions are mapped using a relational semantics: every action returns the set of variable valuations (records) reachable from its input valuation. As a result, no intermediate variables appear in the TLA+ states.
- The values of the variables written in the in-event action are also stored in `<variable>__in` variables to support the back-annotation of the inputs. These variables do not affect the behavior of the model and are excluded from the state fingerprints of TLC (`VIEW`) in the case of invariant checking.
- Nondeterministically assigned (havocked) variables must have a finite domain: integer variables can take the values that are relevant with respect to the predicates of the model (similarly to the [Spin](../promela/README.md) integration).
- Rational and decimal numbers are not supported by TLC.
- TLC is an explicit-state model checker: every combination of input values (in-events and their parameters, as well as the messages and parameters of asynchronous environments) is enumerated in every step. Thus, TLC is best suited for models with small input domains; consider using the model reduction (`optimize-model`) and slicing features of Gamma for models with many inputs or with parameters of large domains, or Apalache.
- The specification contains a second, equivalent next-state relation for Apalache (`GammaSymbolicNext`), in which every action is mapped to a predicate that holds iff its continuation holds for some reachable valuation. TLC is efficient with the set-based relation (identical intermediate valuations are merged), whereas Apalache is efficient with the predicate-based one. The specification also contains the type annotations required by Apalache (as comments, which are ignored by TLC); arrays are typed as sequences.
- XSTS assertions are checked by TLC (`Assert`) but not by Apalache.

## Property specification

TLA+ supports linear-time temporal logic (LTL) properties without the *next* (**X**) operator due to stuttering insensitivity. Gamma supports the following properties:

- **A G** p (invariants): checked as TLC invariants (most efficient),
- **E F** p (reachability): checked as the negated invariant, i.e., a counterexample is a witness for the reachability of p,
- LTL formulas built from the **F** (`<>`) and **G** (`[]`) operators, e.g., **A G** (p → **F** q): checked as TLC temporal properties assuming weak fairness of `Next`. Apalache checks them (`--temporal`) on the infinite executions of the model, i.e., without stuttering lassos, which corresponds to the weak fairness of `Next` as long as `Next` is enabled.

The **U**, **R** and **X** operators, as well as (nested) CTL formulas are not supported.
