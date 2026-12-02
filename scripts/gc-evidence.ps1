# Count completed event records, never phase starts or per-worker statistics.
function Get-GcLogSignals {
    [CmdletBinding(DefaultParameterSetName = 'Text')]
    param(
        [Parameter(ParameterSetName = 'Text', Position = 0)]
        [AllowEmptyString()][string]$Logs,
        [Parameter(Mandatory, ParameterSetName = 'Files')]
        [AllowEmptyCollection()][IO.FileInfo[]]$LogFiles
    )

    $counts = [ordered]@{
        fullGcSummaryLines = 0
        explicitSystemGcFullLines = 0
        evacuationFailureCollections = 0
        evacuationFailureMentions = 0
        allocationStallEvents = 0
    }
    $available = $false
    $failedCollections = [Collections.Generic.HashSet[string]]::new()
    $sources = $LogFiles
    if ($PSCmdlet.ParameterSetName -eq 'Text') { $sources = @($Logs) }
    foreach ($source in $sources) {
        $reader = if ($source -is [IO.FileInfo]) { $source.OpenText() } else { [IO.StringReader]::new($source) }
        try {
            while ($null -ne ($line = $reader.ReadLine())) {
                if (-not $available -and $line -match '\[gc(?:,|\s*\])') { $available = $true }

                if ($line.Contains('Pause Full') -and $line -cmatch '\[gc\s*\].*Pause Full.*\d+(?:\.\d+)?ms') {
                    $counts.fullGcSummaryLines++
                    if ($line -cmatch 'Pause Full.*System\.gc\(\).*\d+(?:\.\d+)?ms') {
                        $counts.explicitSystemGcFullLines++
                    }
                }
                if ($line -match 'Evacuation Fail|To-space exhausted') {
                    $counts.evacuationFailureMentions += [regex]::Matches($line, '(?i)Evacuation Fail|To-space exhausted').Count
                    if ($line -cmatch '\[gc\s*\].*GC\((\d+)\).*Pause Young.*\(Evacuation Failure[^)]*\)') {
                        [void]$failedCollections.Add($Matches[1])
                    }
                }
                if ($line.Contains('Allocation Stall (')) {
                    $counts.allocationStallEvents += [regex]::Matches($line, 'Allocation Stall \(').Count
                }
            }
        } finally {
            $reader.Dispose()
        }
    }
    $counts.evacuationFailureCollections = $failedCollections.Count
    if (-not $available) {
        foreach ($key in @($counts.Keys)) { $counts[$key] = $null }
    }
    $counts.gcLogEvidenceAvailable = $available
    return [pscustomobject]$counts
}
